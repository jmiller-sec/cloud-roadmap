package com.josephmiller.cloudroadmap

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class BurnoutTest {
    private fun d(s: String) = LocalDate.parse(s)
    private fun finish(r: Roadmap, b: StudyBundle, day: LocalDate) {
        if (!Gate.passed(r, b.n)) Gate.record(r, b, 3, day) // pass the recall gate first
        b.sections.forEach { s -> if (b.key(s.id) !in r.studyDone) r.toggleTask(StudyPlan.sectionTask(b, s), day) }
    }

    @Test fun planCIsOneOneThreeAndOffDaysStayOff() {
        val r = Roadmap()
        val week = (0..6L).map { d("2026-11-29").plusDays(it) } // Sun Nov 29 .. Sat Dec 5
        val counts = week.associate { it.dayOfWeek.name.take(3) to StudyPlan.bundlesToday(it, r).size }
        assertEquals(mapOf("SUN" to 0, "MON" to 0, "TUE" to 1, "WED" to 0, "THU" to 1, "FRI" to 0, "SAT" to 3), counts)
        listOf("SUN", "MON", "WED", "FRI").forEach { k -> assertEquals(listOf("rest"), StudyPlan.tasksFor(week.first { it.dayOfWeek.name.take(3) == k }, r).map { it.stream }) }
        assertEquals(26, Bundles.all.size)
        assertEquals(listOf(1), StudyPlan.bundlesToday(d("2026-12-01"), r).map { it.n })
        assertEquals(listOf(1, 2, 3), StudyPlan.bundlesToday(d("2026-12-05"), r).map { it.n })
        // Each bundle is Sophia + a practice room/video + (usually) Packet Tracer + note.
        assertTrue(Bundles.all.all { b -> b.sections.any { it.id == "sophia" } && b.sections.last().id == "note" })
        assertEquals(17, Bundles.all.count { b -> b.sections.any { it.id == "pt" } })
        assertTrue(Bundles.all.drop(1).all { it.sections.first().id == "warm" })
    }

    @Test fun sleepOnlyLightensTheDay() {
        val r = Roadmap()
        val tue = d("2026-12-08"); val sat = d("2026-12-12")
        assertEquals(1, Burnout.bundlesFor(r, tue)); assertEquals(120, Burnout.capMin(tue, r))
        r.sleep[tue.toString()] = 400   // 6h40: short
        assertEquals(1, Burnout.bundlesFor(r, tue)); assertEquals(90, Burnout.capMin(tue, r))
        r.sleep[tue.toString()] = 300   // 5h: low -> videos + quiz only
        assertEquals(0, Burnout.bundlesFor(r, tue))
        assertTrue(Burnout.sleepNote(r, tue)!!.contains("light night"))
        r.sleep[sat.toString()] = 400; assertEquals(2, Burnout.bundlesFor(r, sat)); assertEquals(360, Burnout.capMin(sat, r))
        r.sleep[sat.toString()] = 300; assertEquals(1, Burnout.bundlesFor(r, sat))
        r.sleep[sat.toString()] = 480; assertEquals(3, Burnout.bundlesFor(r, sat))
        // Synced between devices.
        assertEquals(480, Roadmap.fromJson(r.toJson()).sleep[sat.toString()])
    }

    @Test fun threeShortNightsInThreeWeeksInARowMeansRest() {
        val r = Roadmap()
        // Weeks ending Dec 5, Dec 12, Dec 19: three nights under 5h30 each.
        listOf("2026-12-01","2026-12-02","2026-12-03","2026-12-08","2026-12-09","2026-12-10","2026-12-15","2026-12-16","2026-12-17").forEach { r.sleep[it] = 300 }
        assertTrue(Burnout.isRestWeek(r, d("2027-01-05")).not()) // week of Dec 26 skipped, but week ending Jan 2 had no low nights
        r.sleep["2026-12-29"] = 300; r.sleep["2026-12-30"] = 300; r.sleep["2026-12-31"] = 300
        assertTrue(Burnout.isRestWeek(r, d("2027-01-05")))
    }

    @Test fun sleepAndCheckinMustAgreeLowerWins() {
        val r = Roadmap(); val tue = d("2026-12-08"); val sat = d("2026-12-12")
        assertTrue(Gate.needsCheckin(r, tue)); assertFalse(Gate.needsCheckin(r, d("2026-12-09")))
        // Feels great but slept 5h: sleep wins.
        r.sleep[tue.toString()] = 300; Gate.setCheckin(r, tue, 5)
        assertEquals(1, Gate.score(r, tue)); assertEquals(0, Burnout.bundlesFor(r, tue))
        // Slept 8h but feels drained (2): check-in wins.
        r.sleep[sat.toString()] = 480; Gate.setCheckin(r, sat, 2)
        assertEquals(1, Burnout.bundlesFor(r, sat))
        // Both good = full day.
        Gate.setCheckin(r, sat, 4); assertEquals(3, Burnout.bundlesFor(r, sat))
        // No watch data after check-in = reduced, not full.
        val thu = d("2026-12-10"); Gate.setCheckin(r, thu, 5)
        assertEquals(2, Gate.score(r, thu)); assertEquals(90, Burnout.capMin(thu, r))
        // Check-in 1 = rest day no matter how you slept.
        r.sleep[thu.toString()] = 500; Gate.setCheckin(r, thu, 1)
        assertEquals(listOf("rest"), StudyPlan.tasksFor(thu, r).map { it.stream })
        assertEquals(4, Roadmap.fromJson(r.toJson()).checkin[sat.toString()])
    }

    @Test fun recallGateLocksBundleUntilPassed() {
        val r = Roadmap(); val day = d("2026-12-03")
        val b1 = Bundles.all[0]; val b2 = Bundles.all[1]
        assertTrue(Gate.passed(r, 1)) // nothing to recall before lesson 1
        finish(r, b1, d("2026-12-01"))
        assertFalse(Gate.passed(r, 2))
        val sophia = StudyPlan.sectionTask(b2, b2.sections.first { it.id == "sophia" })
        r.toggleTask(sophia, day); assertFalse(sophia.key in r.studyDone) // locked
        assertFalse(Gate.record(r, b2, 1, day)); assertFalse(Gate.needsReview(r, 2))
        assertNotEquals(Gate.questions(2, day, Roadmap()).map { it.q }, Gate.questions(2, day, r).map { it.q }) // new questions on retry
        assertFalse(Gate.record(r, b2, 0, day)); assertTrue(Gate.needsReview(r, 2)) // 2 misses: rewatch first
        Gate.markReviewed(r, 2); assertFalse(Gate.needsReview(r, 2))
        assertTrue(Gate.record(r, b2, 2, day)); assertTrue(Gate.passed(r, 2))
        r.toggleTask(sophia, day); assertTrue(sophia.key in r.studyDone)
    }

    @Test fun warmupSaturdaysNeedFullDayForHandsOn() {
        val r = Roadmap(); val s1 = d("2026-11-14")
        assertTrue(Gate.needsCheckin(r, s1)); assertEquals(60, Burnout.capMin(s1, r))
        Gate.setCheckin(r, s1, 5) // no sleep data: videos only
        assertEquals(listOf("vid:1:pn", "vid:1:nc"), StudyPlan.tasksFor(s1, r).filter { it.stream != "rest" }.map { it.key })
        r.sleep[s1.toString()] = 450
        assertEquals(listOf("vid:1:pn", "vid:1:nc", "todo:warm1_pt"), StudyPlan.tasksFor(s1, r).filter { it.stream != "rest" }.map { it.key })
        assertEquals(0, Burnout.bundlesFor(r, s1))
        assertFalse(Gate.videoUnlocked(r, 2)); r.studyDone.add("vid:1:pn"); assertTrue(Gate.videoUnlocked(r, 2))
    }

    @Test fun missedDaysNeverStack() {
        val r = Roadmap()
        // Skip Tue + Thu entirely: Saturday still shows exactly 3, starting from bundle 1.
        assertEquals(listOf(1, 2, 3), StudyPlan.bundlesToday(d("2026-12-05"), r).map { it.n })
        // Half-finish bundle 1 on Tuesday: Thursday shows bundle 1 again (resume), not 1 + 2.
        val b1 = Bundles.byN(1)
        r.toggleTask(StudyPlan.sectionTask(b1, b1.sections[0]), d("2026-12-01"))
        assertEquals(listOf(1), StudyPlan.bundlesToday(d("2026-12-03"), r).map { it.n })
        assertTrue(r.dayDone(d("2026-12-01")))
        // A bundle finished today stays on screen today.
        finish(r, b1, d("2026-12-03"))
        assertEquals(listOf(1), StudyPlan.bundlesToday(d("2026-12-03"), r).map { it.n })
        assertEquals(listOf(2), StudyPlan.bundlesToday(d("2026-12-08"), r).map { it.n })
        assertEquals(Status.WORKING, r.item("cs1015")!!.status)
    }

    @Test fun nothingBeforeDec1ThenSetupPlusBundle1() {
        val r = Roadmap()
        (0..19L).map { d("2026-11-11").plusDays(it) }.filter { it !in Gate.WARMUP }.forEach {
            assertEquals(it.toString(), listOf("rest"), StudyPlan.tasksFor(it, r).filter { t -> t.stream != "money" }.map { t -> t.stream })
        }
        val dec1 = StudyPlan.tasksFor(d("2026-12-01"), r)
        assertEquals(listOf("todo:setup_sophia", "todo:setup_thm"), dec1.filter { it.stream == "todo" }.map { it.key })
        assertTrue(dec1.any { it.key == "b:1:sophia" })
        assertTrue(StudyPlan.tasksFor(d("2026-12-03"), r).none { it.stream == "todo" })
    }

    @Test fun offWeeksAreEmpty() {
        val r = Roadmap()
        listOf("2026-11-24", "2026-11-26", "2026-11-28", "2026-12-22", "2026-12-24", "2026-12-26").forEach {
            assertEquals(it, listOf("rest"), StudyPlan.tasksFor(d(it), r).filter { t -> t.stream != "money" }.map { t -> t.stream })
        }
    }

    @Test fun twoLowRatingsDropSaturdayToTwoAndRecover() {
        val r = Roadmap()
        r.energy["2026-12-01"] = 2; r.energy["2026-12-03"] = 1
        assertEquals(Mode.B, Burnout.mode(r, d("2026-12-05")))
        assertEquals(2, StudyPlan.bundlesToday(d("2026-12-05"), r).size)
        assertEquals(1, StudyPlan.bundlesToday(d("2026-12-08"), r).size) // weekdays stay 1
        r.energy["2026-12-05"] = 4
        assertEquals(Mode.C, Burnout.mode(r, d("2026-12-08")))
        assertEquals(3, StudyPlan.bundlesToday(d("2026-12-12"), r).size)
    }

    @Test fun threeLowWeeksGiveARestWeekThenResume() {
        val r = Roadmap()
        listOf("2026-11-10", "2026-11-12", "2026-11-14", "2026-11-17", "2026-11-19", "2026-11-21", "2026-12-01", "2026-12-03", "2026-12-05").forEach { r.energy[it] = 1 }
        assertEquals(Mode.REST, Burnout.mode(r, d("2026-12-08")))
        assertEquals(listOf("rest"), StudyPlan.tasksFor(d("2026-12-12"), r).map { it.stream })
        assertTrue(StudyPlan.tasksFor(d("2026-12-12"), r)[0].task.contains("Rest week"))
        assertNotEquals(Mode.REST, Burnout.mode(r, d("2026-12-15"))) // the rest week itself has no ratings
    }

    @Test fun timerCapsAndOverride() {
        val r = Roadmap()
        val tue = d("2026-11-10")
        val t0 = 1_000_000_000_000L
        Burnout.startTimer(r, tue, t0)
        assertEquals(30, Burnout.minutesOn(r, tue, t0 + 30 * 60_000L))
        assertEquals(50, Burnout.minutesOn(r, tue, t0 + 90 * 60_000L)) // a block never counts past 50
        Burnout.stopTimer(r, t0 + 90 * 60_000L)
        assertEquals(50, r.studyMin[tue.toString()])
        r.studyMin[tue.toString()] = 120
        assertTrue(Burnout.capReached(r, tue, t0))
        Burnout.recordOverride(r, tue, 4, 5) // not perfect: no extra time, no retry
        assertTrue(Burnout.capReached(r, tue, t0)); assertTrue(Burnout.overrideUsed(r, tue))
        val sat = d("2026-12-05")
        r.studyMin[sat.toString()] = 360
        Burnout.recordOverride(r, sat, 5, 5)
        assertFalse(Burnout.capReached(r, sat, t0))
        assertEquals(390, Burnout.capMin(sat, r))
        r.energy["2026-11-17"] = 1; r.energy["2026-11-19"] = 1
        Burnout.recordOverride(r, d("2026-11-20"), 5, 5) // passed: this week stays on Plan C
        assertEquals(Mode.C, Burnout.mode(r, d("2026-11-21")))
    }

    @Test fun quizBankCoversEveryUnit() {
        (1..5).forEach { u ->
            assertTrue(Quiz.bank.count { it.unit == u } >= 8)
            assertEquals(5, Quiz.pick(u, 5, d("2026-11-14"), "override").distinct().size)
        }
        assertEquals(Quiz.pick(2, 3, d("2026-11-14"), "warm5").map { it.q }, Quiz.pick(2, 3, d("2026-11-14"), "warm5").map { it.q })
        assertTrue(Quiz.bank.all { it.answer in it.options.indices })
    }

    @Test fun afterCs1015JobNightsStudyComAndSoc() {
        val r = Roadmap()
        Bundles.all.forEach { finish(r, it, d("2026-12-31")) }
        assertEquals(Status.DONE, r.item("cs1015")!!.status)
        // Security+ owns these days while it runs; with it finished too, the old after-CS1015 plan applies.
        SecPlus.all.forEach { l -> SecPlus.tasks(l).forEach { if (!r.isDone(it)) r.toggleTask(it, d("2026-12-31")) } }
        StudyPlan.tasksFor(d("2027-01-02"), r).let { t -> assertEquals("video", t[0].stream); assertEquals("thm", t.last().stream) } // SOC L1 Saturdays: videos, then the module
        assertEquals("video", StudyPlan.tasksFor(d("2027-01-05"), r)[0].stream)
        assertEquals(listOf("todo", "job"), StudyPlan.tasksFor(d("2027-01-19"), r).map { it.stream }) // first job night: resume video, then applications
        assertEquals("job", StudyPlan.tasksFor(d("2027-01-26"), r)[0].stream)
        assertEquals("video", StudyPlan.tasksFor(d("2027-01-21"), r)[0].stream)
        assertEquals("course", StudyPlan.tasksFor(d("2027-02-04"), r)[0].stream) // Study.com Thursdays
        assertTrue(StudyPlan.tasksFor(d("2027-02-04"), r)[0].task.contains("Philosophy 104"))
        val job = StudyPlan.tasksFor(d("2027-01-19"), r).first { it.stream == "job" }
        r.toggleTask(job, d("2027-01-19"))
        assertTrue(r.dayDone(d("2027-01-19")))
        assertEquals(Status.WORKING, r.item("helpdesk_job")!!.status)
    }

    @Test fun stateSurvivesSaveAndLoad() {
        val r = Roadmap()
        r.energy["2026-11-10"] = 3; r.studyMin["2026-11-10"] = 75; r.portfolio["1"] = "Built a LAN"
        r.timerStart = 123L; r.timerDay = "2026-11-10"
        r.studyDone.add("fix:v40") // an up-to-date install: the one-time v4.0 cleanup already ran
        val b1 = Bundles.byN(1)
        finish(r, b1, d("2026-11-10"))
        val r2 = Roadmap.fromJson(r.toJson())
        assertEquals(3, r2.energy["2026-11-10"]); assertEquals(75, r2.studyMin["2026-11-10"])
        assertEquals("Built a LAN", r2.portfolio["1"]); assertEquals(123L, r2.timerStart)
        assertTrue(Bundles.isDone(r2, b1))
    }

    @Test fun sundayNov15IsLesson1VideosThenTwoIntroRooms() {
        val r = Roadmap(); val sun = d("2026-11-15")
        assertEquals(60, Burnout.capMin(sun, r))
        // Low sleep or a low check-in: videos only.
        r.checkin["2026-11-15"] = 4; r.sleep["2026-11-15"] = 300
        assertEquals(listOf("vid:1:pn", "vid:1:nc"), StudyPlan.tasksFor(sun, r).filter { it.stream != "rest" }.map { it.key })
        // Both good: the two intro rooms follow the videos. No lesson room, no Packet Tracer.
        r.sleep["2026-11-15"] = 470
        assertEquals(listOf("vid:1:pn", "vid:1:nc", "todo:warm_thm_off", "todo:warm_thm_def"), StudyPlan.tasksFor(sun, r).filter { it.stream != "rest" }.map { it.key })
        // Nov 21 starts the Packet Tracer course from the beginning, since the first half was never done.
        r.checkin["2026-11-21"] = 5; r.sleep["2026-11-21"] = 480
        assertTrue(StudyPlan.tasksFor(d("2026-11-21"), r).first { it.key == "todo:warm2_pt" }.task.contains("first half"))
    }

    @Test fun warmupHandsOnBarIsSixHoursAndThreeFromNov21() {
        val r = Roadmap(); val sun = d("2026-11-15"); val sat = d("2026-11-21")
        // Nov 15 keeps the old bar: 6h13 with a 4 stays videos only, even after the change.
        r.checkin["2026-11-15"] = 4; r.sleep["2026-11-15"] = 373
        assertFalse(Gate.warmupFull(r, sun))
        // Nov 21: 6h+ and 3+ opens it; either one short keeps it shut; no sleep reading keeps it shut.
        r.checkin["2026-11-21"] = 3; r.sleep["2026-11-21"] = 360
        assertTrue(Gate.warmupFull(r, sat))
        r.sleep["2026-11-21"] = 359; assertFalse(Gate.warmupFull(r, sat))
        r.sleep["2026-11-21"] = 480; r.checkin["2026-11-21"] = 2; assertFalse(Gate.warmupFull(r, sat))
        r.checkin["2026-11-21"] = 5; r.sleep.remove("2026-11-21"); assertFalse(Gate.warmupFull(r, sat))
    }

    @Test fun carMovesToMarch() {
        val r = Roadmap(); r.applyOneTimeFixes(d("2026-11-17"))
        assertEquals(d("2027-03-01"), r.item("car")!!.end)
        assertTrue(r.item("car")!!.locked)
        assertTrue(r.item("k401_check")!!.title.contains("IRA"))
    }

    @Test fun applicationsWaitUntilOct5AndTuesdaysArePrepUntilThen() {
        val prep = Burnout.jobTask(d("2027-01-26"))!!
        assertTrue(prep.where.contains("job prep") && !prep.task.contains("applications"))
        assertTrue(Burnout.jobTask(d("2027-10-05"))!!.task.startsWith("Send 5"))
        val r = Roadmap(); r.studyDone.add("fix:v40"); r.applyOneTimeFixes(d("2026-11-17"))
        assertEquals(d("2027-10-05"), r.item("apply")!!.start)
        assertEquals(d("2028-12-01"), r.item("soc_apply")!!.start)
        assertEquals(1, r.items.count { it.id == "college_save" })
    }

    @Test fun paydaySavingsStep() {
        assertEquals(17, Savings.paydays.size)
        val r = Roadmap()
        val t = StudyPlan.tasksFor(d("2026-11-22"), r)
        assertEquals("save:2026-11-22", t[0].key); assertEquals("money", t[0].stream)
        assertTrue(t[0].task.contains("\$300 to the car fund"))
        assertTrue(Savings.paydayTask(d("2027-03-07"), r)!!.task.startsWith("Move \$200 to WGU"))
        assertNull(Savings.paydayTask(d("2026-11-23"), r)); assertNull(Savings.paydayTask(d("2027-08-07"), r))
        Savings.paydays.forEach { r.studyDone.add(Savings.key(it)) }
        assertEquals(2100, Savings.carSaved(r)); assertEquals(3400, Savings.wguSaved(r))
    }

    @Test fun actualAmountsCountNotJustTicks() {
        val r = Roadmap()
        Savings.recordPayday(r, d("2026-11-22"), 250, 200)
        Savings.recordExtra(r, d("2026-11-30"), -100, 0)
        r.studyDone.add(Savings.key(d("2026-12-07"))) // old-style tick: counts as the plan amount
        assertEquals(250 - 100 + 300, Savings.carSaved(r)); assertEquals(400, Savings.wguSaved(r))
        val day = d("2026-12-07")
        assertEquals(450 - 600, Savings.gap(r, "car", Savings.carSeries(r, day), day))
        val back = Roadmap.fromJson(r.toJson()); assertEquals(r.money, back.money)
        val t = StudyPlan.tasksFor(d("2026-11-22"), r).first { it.stream == "money" }
        r.toggleTask(t, d("2026-11-22")); assertEquals(0, Savings.amountOn(r, "car", d("2026-11-22")))
    }

    @Test fun everyDayNamesItsExactVideo() {
        // All 26 lessons carry two exact YouTube links, in the bundle, in order: first video before Sophia, second after.
        assertEquals(26, Videos.lessons.size)
        Videos.lessons.forEach { p -> listOf(p.pn, p.chuck).forEach { v -> assertTrue(v.url.startsWith("https://youtu.be/") && v.id.length == 11 && v.mins > 0) } }
        Bundles.all.forEach { b ->
            val ids = b.sections.map { it.id }
            assertTrue(ids.indexOf("pn") < ids.indexOf("sophia") && ids.indexOf("sophia") < ids.indexOf("nc") && ids.last() == "note")
            assertEquals(Videos.lessonByBundle[b.n]!!.pn.url, b.sections.first { it.id == "pn" }.url)
        }
        // Steps open in order, and a passed quick check counts in the bundle and the Videos tab alike.
        val r = Roadmap(); val b1 = Bundles.byN(1)
        assertTrue(b1.inOrder(r.studyDone, "pn")); assertFalse(b1.inOrder(r.studyDone, "sophia"))
        assertFalse(Gate.recordVideo(r, b1.key("pn"), 1)); assertFalse(b1.inOrder(r.studyDone, "sophia"))
        assertTrue(Gate.recordVideo(r, b1.key("pn"), 2)); assertTrue(b1.inOrder(r.studyDone, "sophia"))
        assertTrue("vid:1:pn" in r.studyDone)
        // No search links left anywhere in the TryHackMe weeks; Saturday lists the week's videos before the module.
        ThmPlan.weeks.forEach { w -> listOfNotNull(w.tue, w.thu).forEach { assertTrue(it.url.startsWith("https://youtu.be/")) } }
        // First job-hunt Tuesday has its resume video first.
        assertEquals("todo:job_resume_vid", StudyPlan.tasksFor(d("2027-01-19"), Roadmap().also { rr -> Bundles.all.forEach { finish(rr, it, d("2027-01-16")) } })[0].key)
        // Projects with a starter video show it before step 1.
        assertTrue(Projects.videos.keys.all { id -> Projects.all.any { it.id == id } })
    }
}

class RenameTest {
    @org.junit.Test fun oldFeedLinkMovesToNewAccount() {
        val r = Roadmap(feedUrl = "https://raw.githubusercontent.com/jos492/cloud-roadmap-feed/main/updates.json")
        org.junit.Assert.assertEquals(Roadmap.DEFAULT_FEED, Roadmap.fromJson(r.toJson()).feedUrl)
        org.junit.Assert.assertTrue(Roadmap.DEFAULT_FEED.contains("/jmiller-sec/"))
    }
}
