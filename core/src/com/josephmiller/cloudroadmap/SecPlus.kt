package com.josephmiller.cloudroadmap

import java.time.LocalDate

/** One Professor Messer SY0-701 video. [id] is the exact YouTube video, taken from Messer's own SY0-701 course page (checked 2026-12-19). */
class SecVideo(val title: String, val objective: String, val id: String, val mins: Int, val review: Boolean = false) {
    val url get() = "https://youtu.be/$id"
}

/**
 * One Security+ lesson: a TryHackMe Cyber Security 101 room (in the path's own order) plus the Messer video(s) that match it.
 * [room] is null for "Exam topics" lessons: exam objectives no room covers, so they're videos only.
 */
class SecLesson(val n: Int, val title: String, val room: String?, val videos: List<SecVideo>) {
    val roomUrl get() = room?.let { "https://tryhackme.com/room/$it" }
    val roomKey get() = "sp:$n:room"
    fun videoKey(i: Int) = "sp:$n:v$i"
    val keys get() = listOfNotNull(room?.let { roomKey }) + videos.indices.map { videoKey(it) }
    val minutes get() = (if (room != null) 60 else 0) + videos.sumOf { it.mins }
}

/**
 * Security+ (SY0-701) plan, replacing CS1015 from Dec 22 2026 (Dec 19 decision: certs instead of WGU transfer courses).
 * - All 55 rooms of TryHackMe's Cyber Security 101 path, in path order (Security Principles pulled up to lesson 2),
 *   each paired with the Messer video(s) for the same exam topic.
 * - All 121 Messer SY0-701 videos are used exactly once; topics no room covers become "Exam topics" lessons.
 * - Same days as before: Tue + Thu 1 lesson, Saturday 3 (Plan B: 2). Every step is a check-off, in order.
 *   Anything not finished just shows up again next study day. Missed days never stack.
 */
object SecPlus {
    val START: LocalDate = LocalDate.parse("2026-12-22")
    const val PATH = "https://tryhackme.com/path/outline/cybersecurity101"

    private fun v(title: String, obj: String, id: String, mins: Int, review: Boolean = false) = SecVideo(title, obj, id, mins, review)
    private fun L(n: Int, title: String, room: String?, vararg vs: SecVideo) = SecLesson(n, title, room, vs.toList())

    val all = listOf(
        L(1, "Offensive Security Intro", "offensivesecurityintro", v("How to Pass Your SY0-701 Security+ Exam", "0.1", "KiEptGbnEBc", 10), v("Threat Actors", "2.1", "6xUH0t6ugIM", 10)),
        L(2, "Security Principles", "securityprinciples", v("The CIA Triad", "1.2", "SBcDGb9l6yo", 5), v("Non-repudiation", "1.2", "XxnCxPEllMg", 8), v("Authentication, Authorization, and Accounting", "1.2", "AhaZtj5P2a8", 9), v("Zero Trust", "1.2", "zC_Pndpg8-c", 10)),
        L(3, "Defensive Security Intro", "defensivesecurityintro", v("Security Controls", "1.1", "STM3EUvL7wg", 12), v("Deception and Disruption", "1.2", "X_qfMVty4ts", 4)),
        L(4, "Search Skills", "searchskills", v("Threat Intelligence", "4.3", "86fruE9jkKk", 5)),
        L(5, "Exam topics: Gap Analysis + Physical Security", null, v("Gap Analysis", "1.2", "cuTVyyS5C7M", 7), v("Physical Security", "1.2", "YtT8q2mUM9c", 8), v("Physical Attacks", "2.4", "oIpOuTX2HRs", 4)),
        L(6, "Linux Fundamentals Part 1", "linuxfundamentalspart1", v("Operating System Vulnerabilities", "2.3", "narir8qpGq8", 4), v("Operating System Security", "4.5", "4dpTyRM6BU8", 3)),
        L(7, "Linux Fundamentals Part 2", "linuxfundamentalspart2", v("Access Controls", "4.6", "9ANHcZwJfdQ", 8)),
        L(8, "Linux Fundamentals Part 3", "linuxfundamentalspart3", v("Malicious Updates", "2.3", "KbtUrdBy9Yo", 6), v("Secure Baselines", "4.1", "BWPJD9Eb9iE", 4)),
        L(9, "Windows Fundamentals 1", "windowsfundamentals1xbx", v("Hardening Targets", "4.1", "YQKbs0ug0XQ", 10)),
        L(10, "Windows Fundamentals 2", "windowsfundamentals2x0x", v("Endpoint Security", "4.5", "83pCkSSj1IQ", 9)),
        L(11, "Windows Fundamentals 3", "windowsfundamentals3xzx", v("Encrypting Data", "1.4", "jpsc4c7lntw", 10), v("Mitigation Techniques", "2.5", "Fc8ZJfmapbI", 7)),
        L(12, "Active Directory Basics", "winadbasics", v("Identity and Access Management", "4.6", "ZoOyyqhptik", 13), v("Password Security", "4.6", "eMOe-PLBy1k", 6)),
        L(13, "Exam topics: Change Management", null, v("Change Management", "1.3", "48wRbMdHFVI", 11), v("Technical Change Management", "1.3", "H9TYNjcpl-0", 11)),
        L(14, "Windows Command Line", "windowscommandline", v("Hardening Techniques", "2.5", "wXoC46Qr_9Q", 12)),
        L(15, "Windows PowerShell", "windowspowershell", v("Scripting and Automation", "4.7", "R9ojg881dLs", 8)),
        L(16, "Linux Shells", "linuxshells", v("Malicious Code", "2.4", "xDhUBQ_lnUA", 4)),
        L(17, "Networking Concepts", "networkingconcepts", v("Network Infrastructure Concepts", "3.1", "jd001Hj7XWM", 7), v("Secure Infrastructures", "3.2", "l64La1xYXL4", 6)),
        L(18, "Networking Essentials", "networkingessentials", v("On-path Attacks", "2.4", "M_Af6_8JTuo", 6), v("Segmentation and Access Control", "2.5", "yDeDGCh_PDs", 6), v("Port Security", "3.2", "QhLQ6J4satw", 4)),
        L(19, "Networking Core Protocols", "networkingcoreprotocols", v("DNS Attacks", "2.4", "BoxeL5ybOXI", 9), v("Email Security", "4.5", "v6ht9efsnRI", 7)),
        L(20, "Networking Secure Protocols", "networkingsecureprotocols", v("Secure Protocols", "4.5", "9NAKCyOtFH0", 5), v("Secure Communication", "3.2", "uU3e_ntg-3g", 10)),
        L(21, "Wireshark: The Basics", "wiresharkthebasics", v("Indicators of Compromise", "2.4", "x72hG9GvkaQ", 11)),
        L(22, "Tcpdump: The Basics", "tcpdump", v("Denial of Service", "2.4", "Z7OntvK--PQ", 6), v("Replay Attacks", "2.4", "ai6qS13gKRo", 6)),
        L(23, "Nmap: The Basics", "nmap", v("Vulnerability Scanning", "4.3", "9B0mtWk_AM0", 8)),
        L(24, "Exam topics: Wireless + Mobile", null, v("Wireless Attacks", "2.4", "tSLqrKhUvts", 8), v("Securing Wireless and Mobile", "4.1", "iAR6SgvtezY", 9), v("Wireless Security Settings", "4.1", "KaqKoKNEKnE", 11), v("Mobile Device Vulnerabilities", "2.3", "DRfAwwdzYpU", 3)),
        L(25, "Cryptography Basics", "cryptographybasics", v("Encryption Technologies", "1.4", "u61J0xR_XPU", 7), v("Key Exchange", "1.4", "U6BWn81P5Ec", 4)),
        L(26, "Public Key Cryptography Basics", "publickeycrypto", v("Public Key Infrastructure", "1.4", "xHAMEF7-inQ", 9), v("Certificates", "1.4", "cLa94BZH_9s", 15)),
        L(27, "Hashing Basics", "hashingbasics", v("Hashing and Digital Signatures", "1.4", "EcGmQjl6XEo", 10), v("Blockchain Technology", "1.4", "-wqU_2ToP1M", 2)),
        L(28, "John the Ripper: The Basics", "johntheripperbasics", v("Password Attacks", "2.4", "-ZfbifHwEVE", 7), v("Cryptographic Attacks", "2.4", "7aJaEQy6Yoc", 10)),
        L(29, "Moniker Link (CVE-2024-21413)", "monikerlink", v("Phishing", "2.2", "9SD6DRCKZFU", 7), v("Zero-day Vulnerabilities", "2.3", "FDFxGLnZtoY", 3)),
        L(30, "Exam topics: Social Engineering", null, v("Common Threat Vectors", "2.2", "4lAbGpTDZ18", 17), v("Impersonation", "2.2", "X3yoNAVuKwA", 6), v("Watering Hole Attacks", "2.2", "z413PV6l_Ys", 4), v("Other Social Engineering Attacks", "2.2", "akoDmeV3LQo", 3)),
        L(31, "Metasploit: Introduction", "metasploitintro", v("Penetration Testing", "4.3", "-LevHAzXgFs", 6), v("Penetration Tests", "5.5", "wEMzVfwBiWY", 5)),
        L(32, "Metasploit: Exploitation", "metasploitexploitation", v("Buffer Overflows", "2.3", "0-qeeI5jTqU", 4), v("Race Conditions", "2.3", "MKptc1lPSw8", 5)),
        L(33, "Metasploit: Meterpreter", "meterpreter", v("Other Malware Types", "2.4", "nu27ovJ5rqw", 8)),
        L(34, "Blue", "blue", v("Viruses and Worms", "2.4", "Su8ANmAoerU", 6), v("Vulnerability Remediation", "4.3", "P9xakfmX70c", 9)),
        L(35, "Web Application Basics", "webapplicationbasics", v("Application Security", "4.1", "fFvXy3WkLpA", 8)),
        L(36, "JavaScript Essentials", "javascriptessentials", v("Cross-site Scripting", "2.3", "PKgw0CLZIhE", 9)),
        L(37, "SQL Fundamentals", "sqlfundamentals", v("SQL Injection", "2.3", "qFUOLkEk8AQ", 5)),
        L(38, "Burp Suite: The Basics", "burpsuitebasics", v("Application Attacks", "2.4", "yRSqIGjeb7s", 12)),
        L(39, "Hydra", "hydra", v("Misconfiguration Vulnerabilities", "2.3", "NBKzlUqzVmE", 7)),
        L(40, "Gobuster: The Basics", "gobusterthebasics", v("Web Filtering", "4.5", "I_c0D49uCwQ", 10)),
        L(41, "Shells Overview", "shellsoverview", v("An Overview of Malware", "2.4", "-eZs8wjjGGE", 6)),
        L(42, "SQLMap: The Basics", "sqlmapthebasics", v("SQL Injection", "2.3", "qFUOLkEk8AQ", 5, review = true)),
        L(43, "Exam topics: Cloud + Infrastructure", null, v("Cloud Infrastructures", "3.1", "8qpQ8Q6xxiU", 10), v("Other Infrastructure Concepts", "3.1", "HDiNPPrGhzE", 14), v("Infrastructure Considerations", "3.1", "Ap3Z_0ZdqpQ", 14), v("Cloud-specific Vulnerabilities", "2.3", "V2DCYO-sWRQ", 4)),
        L(44, "SOC Fundamentals", "socfundamentals", v("Security Monitoring", "4.4", "np2WI_rM-Ok", 10)),
        L(45, "Digital Forensics Fundamentals", "digitalforensicsfundamentals", v("Digital Forensics", "4.8", "UtDWApdO8Zk", 10)),
        L(46, "Incident Response Fundamentals", "incidentresponsefundamentals", v("Incident Response", "4.8", "X2UiMLxRdhE", 9), v("Incident Planning", "4.8", "CYFe16lCRMk", 7)),
        L(47, "Logs Fundamentals", "logsfundamentals", v("Log Data", "4.9", "EDru1LTYDJw", 14)),
        L(48, "Introduction to SIEM", "introtosiem", v("Security Tools", "4.4", "nNiNTviiacU", 14), v("Monitoring Data", "4.5", "ZDJ-BLPLWq4", 7)),
        L(49, "Firewall Fundamentals", "firewallfundamentals", v("Firewalls", "4.5", "VgNyh4HEqSU", 12), v("Firewall Types", "3.2", "mq1HRM-zGtQ", 8)),
        L(50, "IDS Fundamentals", "idsfundamentals", v("Intrusion Prevention", "3.2", "7QuYupuic3Q", 5), v("Network Appliances", "3.2", "WlOslEy3ztg", 12)),
        L(51, "Vulnerability Scanner Overview", "vulnerabilityscanneroverview", v("Analyzing Vulnerabilities", "4.3", "eyVy1gKCuAU", 10)),
        L(52, "Exam topics: Data + Asset Management", null, v("Data Types and Classifications", "3.3", "R0W0_gZCVzk", 6), v("States of Data", "3.3", "71RQaYQ4QSw", 6), v("Asset Management", "4.2", "BJ2UMB4a04g", 9)),
        L(53, "CyberChef: The Basics", "cyberchefbasics", v("Obfuscation", "1.4", "LfuTMzZke4g", 8)),
        L(54, "CAPA: The Basics", "capabasics", v("Spyware and Bloatware", "2.4", "-VmI3xFJw78", 4)),
        L(55, "REMnux: Getting Started", "remnuxgettingstarted", v("Memory Injections", "2.3", "kBcTczu8FsM", 3), v("Hardware Vulnerabilities", "2.3", "TaTaEvqjjDM", 6)),
        L(56, "FlareVM: Arsenal of Tools", "flarevmarsenaloftools", v("Virtualization Vulnerabilities", "2.3", "t2JrPrzRDLA", 5)),
        L(57, "Exam topics: Resiliency + Recovery", null, v("Resiliency", "3.4", "sb0dRaQbuBA", 10), v("Capacity Planning", "3.4", "WGlT6-gNwqY", 4), v("Recovery Testing", "3.4", "IhT7Odu4xHc", 5), v("Power Resiliency", "3.4", "-EY45MimSBM", 4)),
        L(58, "Exam topics: Backups + Business Impact", null, v("Backups", "3.4", "8mGSwRScqIM", 12), v("Business Impact Analysis", "5.2", "myI-v3mj7Kc", 3), v("Risk Management", "5.2", "cLhUMoQS1a8", 4)),
        L(59, "Careers in Cyber", "careersincyber", v("Data Roles and Responsibilities", "5.1", "gxNi-04yP8Q", 2)),
        L(60, "Training Impact on Teams", "training", v("Security Awareness", "5.6", "W_Npxwk4fbI", 7), v("User Training", "5.6", "WQRZMMLUkGE", 5)),
        L(61, "OWASP Top 10 2025: IAAA Failures", "owasptopten2025one", v("Multifactor Authentication", "4.6", "MpIzA4fNWew", 4)),
        L(62, "OWASP Top 10 2025: Application Design Flaws", "owasptopten2025two", v("Supply Chain Vulnerabilities", "2.3", "WqvCJLpwExY", 9)),
        L(63, "OWASP Top 10 2025: Insecure Data Handling", "owasptopten2025three", v("Protecting Data", "3.3", "leX_Qa7wqB4", 14)),
        L(64, "Exam topics: Security Policies", null, v("Security Policies", "5.1", "5kY9kvzeWjA", 11), v("Security Standards", "5.1", "jBvdRpXaomk", 6), v("Security Procedures", "5.1", "vJINnOZyQNg", 7)),
        L(65, "Exam topics: Governance + Risk", null, v("Security Considerations", "5.1", "4tGFraaP48Q", 5), v("Risk Analysis", "5.2", "Ykx7t54y-oo", 9), v("Risk Management Strategies", "5.2", "pmyuWY7Pbag", 3)),
        L(66, "Exam topics: Third Parties + Compliance", null, v("Third-party Risk Assessment", "5.3", "13KNjPexnEI", 12), v("Agreement Types", "5.3", "HSZxjj1YAh8", 5), v("Compliance", "5.4", "IjJf4jLtONQ", 8), v("Privacy", "5.4", "WGXrbAh0LUI", 5), v("Audits and Assessments", "5.5", "uo2Yw720mv4", 3)),
    )

    fun byN(n: Int) = all.first { it.n == n }
    fun isDone(r: Roadmap, l: SecLesson) = l.keys.all { it in r.studyDone }
    fun next(r: Roadmap) = all.filter { !isDone(r, it) }
    fun done(r: Roadmap) = all.count { isDone(r, it) }

    /** Security+ runs from [START] until every lesson is done. While it runs, CS1015 bundles stay off. */
    fun active(date: LocalDate, r: Roadmap) = !date.isBefore(START) && next(r).isNotEmpty()

    /** Lessons for [date]: ones touched today first, then the next unfinished ones up to today's amount. */
    fun lessonsToday(date: LocalDate, r: Roadmap): List<SecLesson> {
        if (!Burnout.isStudyDay(date) || date.isBefore(START)) return emptyList()
        val target = Burnout.bundlesFor(r, date)
        val started = all.filter { "$date|sp:${it.n}" in r.studyDone }
        val more = next(r).filter { it !in started }.take((target - started.size).coerceAtLeast(0))
        return (started + more).sortedBy { it.n }
    }

    /** The day's check-offs for one lesson: the room first, then each video. */
    fun tasks(l: SecLesson): List<DayTask> {
        val head = "Security+ ${l.n}/${all.size}"
        val room = l.room?.let { listOf(DayTask(l.roomKey, "sproom", "$head · ${l.title}",
            "TryHackMe room: ${l.title}. Answer every task until the room says Completed.", null, l.roomUrl)) } ?: emptyList()
        val vids = l.videos.mapIndexed { i, v ->
            val what = if (v.review) "Rewatch (same topic as this room)" else "Watch"
            DayTask(l.videoKey(i), "spvid", "$head · ${l.title}", "$what: Professor Messer · ${v.title} (${v.mins} min · objective ${v.objective})", null, v.url)
        }
        return room + vids
    }

    /** Security+ steps go strictly in order: a step waits while any earlier Security+ step today is unchecked. */
    fun waits(t: DayTask, earlier: DayTask?) = earlier != null && t.stream in STREAMS && earlier.stream in STREAMS

    /** Lesson number from a key like "sp:12:v0". */
    fun lessonOf(key: String) = key.split(":").getOrNull(1)?.toIntOrNull()

    val STREAMS = setOf("sproom", "spvid")
}
