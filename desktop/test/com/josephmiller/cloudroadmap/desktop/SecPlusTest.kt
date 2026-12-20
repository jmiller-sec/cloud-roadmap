package com.josephmiller.cloudroadmap.desktop

import com.josephmiller.cloudroadmap.*
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class SecPlusTest {
    private fun d(s: String) = LocalDate.parse(s)
    private fun sp(day: LocalDate, r: Roadmap) = StudyPlan.tasksFor(day, r).filter { it.stream in SecPlus.STREAMS }
    private fun finish(r: Roadmap, l: SecLesson, day: LocalDate) = SecPlus.tasks(l).forEach { if (!r.isDone(it)) r.toggleTask(it, day) }

    /** The 55 rooms of TryHackMe's Cyber Security 101 path, in the path's order (from the path page, 2026-12-19). */
    private val pathRooms = ("offensivesecurityintro defensivesecurityintro searchskills linuxfundamentalspart1 linuxfundamentalspart2 linuxfundamentalspart3 " +
        "windowsfundamentals1xbx windowsfundamentals2x0x windowsfundamentals3xzx winadbasics windowscommandline windowspowershell linuxshells networkingconcepts " +
        "networkingessentials networkingcoreprotocols networkingsecureprotocols wiresharkthebasics tcpdump nmap cryptographybasics publickeycrypto hashingbasics " +
        "johntheripperbasics monikerlink metasploitintro metasploitexploitation meterpreter blue webapplicationbasics javascriptessentials sqlfundamentals " +
        "burpsuitebasics hydra gobusterthebasics shellsoverview sqlmapthebasics socfundamentals digitalforensicsfundamentals incidentresponsefundamentals " +
        "logsfundamentals introtosiem firewallfundamentals idsfundamentals vulnerabilityscanneroverview cyberchefbasics capabasics remnuxgettingstarted " +
        "flarevmarsenaloftools securityprinciples careersincyber training owasptopten2025one owasptopten2025two owasptopten2025three").split(" ")

    @Test fun everyRoomOnceInPathOrder() {
        val rooms = SecPlus.all.mapNotNull { it.room }
        assertEquals(55, rooms.size)
        // Same order as the path, except Security Principles is pulled up to lesson 2.
        assertEquals(pathRooms.filter { it != "securityprinciples" }, rooms.filter { it != "securityprinciples" })
        assertEquals("securityprinciples", SecPlus.byN(2).room)
        assertEquals((1..SecPlus.all.size).toList(), SecPlus.all.map { it.n })
    }

    @Test fun everyMesserVideoExactlyOnce() {
        val vids = SecPlus.all.flatMap { it.videos }.filter { !it.review }
        assertEquals(121, vids.size)
        assertEquals(121, vids.map { it.id }.toSet().size)
        assertTrue(vids.all { it.id.length == 11 })
        assertTrue(SecPlus.all.all { it.videos.isNotEmpty() })
        // Spot checks against videos the app already used (same Messer IDs).
        assertEquals("SBcDGb9l6yo", SecPlus.byN(2).videos.first { it.title == "The CIA Triad" }.id)
        assertEquals("STM3EUvL7wg", SecPlus.byN(3).videos.first { it.title == "Security Controls" }.id)
    }

    @Test fun replacesCs1015FromDec22AndFollowsTheWeek() {
        val r = Roadmap()
        // Before Security+ starts, CS1015 is untouched.
        assertTrue(StudyPlan.bundlesToday(d("2026-12-19"), r).isNotEmpty())
        // Dec 22-26 is the Christmas week off.
        listOf("2026-12-22", "2026-12-24", "2026-12-26").forEach { assertTrue(it, sp(d(it), r).isEmpty()) }
        // From then on, no CS1015 bundles.
        assertTrue(StudyPlan.bundlesToday(d("2026-12-29"), r).isEmpty())
        // Tue: lesson 1 = room, then its two videos.
        assertEquals(listOf("sp:1:room", "sp:1:v0", "sp:1:v1"), sp(d("2026-12-29"), r).map { it.key })
        // Off days stay off.
        assertTrue(sp(d("2026-12-30"), r).isEmpty())
        // Nothing done Tuesday: Thursday shows lesson 1 again (it never stacks into 2 lessons).
        assertEquals(listOf(1), SecPlus.lessonsToday(d("2026-12-31"), r).map { it.n })
        // Saturday: 3 lessons.
        assertEquals(listOf(1, 2, 3), SecPlus.lessonsToday(d("2027-01-02"), r).map { it.n })
    }

    @Test fun checkOffCarriesOverAndCounts() {
        val r = Roadmap()
        val tue = d("2026-12-29")
        val l1 = SecPlus.tasks(SecPlus.byN(1))
        r.toggleTask(l1[0], tue) // room only
        assertTrue(r.isDone(l1[0]))
        assertEquals(0, SecPlus.done(r))
        // Half-done lesson 1 comes back Thursday.
        assertEquals(listOf(1), SecPlus.lessonsToday(d("2026-12-31"), r).map { it.n })
        l1.drop(1).forEach { r.toggleTask(it, tue) }
        assertEquals(1, SecPlus.done(r))
        // Finished on Tuesday: it stays on Tuesday's screen, Thursday moves on to lesson 2.
        assertEquals(listOf(1), SecPlus.lessonsToday(tue, r).map { it.n })
        assertEquals(listOf(2), SecPlus.lessonsToday(d("2026-12-31"), r).map { it.n })
        // Unchecking works.
        r.toggleTask(l1[0], tue)
        assertFalse(r.isDone(l1[0]))
        assertEquals(0, SecPlus.done(r))
    }

    @Test fun strictOrderLock() {
        val t = SecPlus.tasks(SecPlus.byN(1))
        assertTrue(SecPlus.waits(t[1], t[0]))
        assertFalse(SecPlus.waits(t[0], null))
        assertFalse(SecPlus.waits(t[1], DayTask("x", "job", "", "")))
    }

    @Test fun videoOnlyLessonsAndSocAfterwards() {
        val r = Roadmap()
        val exam = SecPlus.all.first { it.room == null }
        assertTrue(SecPlus.tasks(exam).all { it.stream == "spvid" })
        // No SOC Level 1 Saturdays or Study.com while Security+ runs.
        assertTrue(StudyPlan.tasksFor(d("2027-01-09"), r).none { it.stream == "thm" || it.stream == "course" })
        // Finish Security+: SOC Level 1 Saturdays start (the SAL1 prep), Study.com does not.
        SecPlus.all.forEach { finish(r, it, d("2027-04-10")) }
        assertFalse(SecPlus.active(d("2027-04-17"), r))
        assertTrue(StudyPlan.tasksFor(d("2027-04-17"), r).any { it.stream == "thm" })
        assertTrue(StudyPlan.tasksFor(d("2027-04-15"), r).none { it.stream == "course" })
    }
}
