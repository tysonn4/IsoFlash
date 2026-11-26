package com.example.isoflash

enum class Os { WINDOWS, LINUX, FREEBSD }

data class IsoEntry(
    val name: String,
    val os: Os,
    val url: String,               // lien direct OU page officielle (Windows)
    val directDownload: Boolean,
    val note: String = ""
)

// ⚠️ Vérifie/mets à jour les URLs (versions) avant publication.
val catalog = listOf(
    IsoEntry("Windows 11", Os.WINDOWS, "https://www.microsoft.com/software-download/windows11", false,
        "Microsoft génère un lien temporaire : téléchargement via la page officielle."),
    IsoEntry("Windows 10", Os.WINDOWS, "https://www.microsoft.com/software-download/windows10ISO", false,
        "Idem. Écriture brute expérimentale (voir limites)."),
    IsoEntry("Linux Mint 22 Cinnamon", Os.LINUX,
        "https://mirrors.edge.kernel.org/linuxmint/stable/22/linuxmint-22-cinnamon-64bit.iso", true),
    IsoEntry("Ubuntu Desktop", Os.LINUX, "https://releases.ubuntu.com/", false, "Choisis la version sur la page."),
    IsoEntry("Debian netinst", Os.LINUX,
        "https://cdimage.debian.org/debian-cd/current/amd64/iso-cd/", false, "Choisis le fichier netinst."),
    IsoEntry("FreeBSD 14 (disc1)", Os.FREEBSD,
        "https://download.freebsd.org/releases/ISO-IMAGES/14.3/FreeBSD-14.3-RELEASE-amd64-disc1.iso", true)
)
