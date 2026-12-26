package com.example.data.presets

import com.example.data.model.CompatibilityTier
import com.example.data.model.WebServicePreset

object WebServiceCatalog {

    val presets: List<WebServicePreset> = listOf(
        WebServicePreset(
            id = "whatsapp",
            packageName = "com.whatsapp",
            nameEn = "WhatsApp",
            nameAr = "واتساب",
            url = "https://web.whatsapp.com",
            accentColorHex = 0xFF25D366,
            symbol = "W",
            desktopPreferred = true,
        ),
        WebServicePreset(
            id = "telegram",
            packageName = "org.telegram.messenger",
            nameEn = "Telegram",
            nameAr = "تيليجرام",
            url = "https://web.telegram.org/k/",
            accentColorHex = 0xFF2AABEE,
            symbol = "T",
        ),
        WebServicePreset(
            id = "instagram",
            packageName = "com.instagram.android",
            nameEn = "Instagram",
            nameAr = "إنستغرام",
            url = "https://www.instagram.com",
            accentColorHex = 0xFFE1306C,
            symbol = "I",
        ),
        WebServicePreset(
            id = "facebook",
            packageName = "com.facebook.katana",
            nameEn = "Facebook",
            nameAr = "فيسبوك",
            url = "https://m.facebook.com",
            accentColorHex = 0xFF1877F2,
            symbol = "F",
        ),
        WebServicePreset(
            id = "messenger",
            packageName = "com.facebook.orca",
            nameEn = "Messenger",
            nameAr = "ماسنجر",
            url = "https://www.messenger.com",
            accentColorHex = 0xFF0099FF,
            symbol = "M",
            desktopPreferred = true,
        ),
        WebServicePreset(
            id = "x_twitter",
            packageName = "com.twitter.android",
            nameEn = "X (Twitter)",
            nameAr = "إكس (تويتر)",
            url = "https://x.com",
            accentColorHex = 0xFF334155,
            symbol = "X",
        ),
        WebServicePreset(
            id = "gmail",
            packageName = "com.google.android.gm",
            nameEn = "Gmail",
            nameAr = "جيميل",
            url = "https://mail.google.com",
            accentColorHex = 0xFFEA4335,
            symbol = "G",
        ),
        WebServicePreset(
            id = "outlook",
            packageName = "com.microsoft.office.outlook",
            nameEn = "Outlook",
            nameAr = "أوتلوك",
            url = "https://outlook.live.com",
            accentColorHex = 0xFF0078D4,
            symbol = "O",
        ),
        WebServicePreset(
            id = "discord",
            packageName = "com.discord",
            nameEn = "Discord",
            nameAr = "ديسكورد",
            url = "https://discord.com/app",
            accentColorHex = 0xFF5865F2,
            symbol = "D",
            desktopPreferred = true,
        ),
        WebServicePreset(
            id = "reddit",
            packageName = "com.reddit.frontpage",
            nameEn = "Reddit",
            nameAr = "ريديت",
            url = "https://www.reddit.com",
            accentColorHex = 0xFFFF4500,
            symbol = "R",
        ),
        WebServicePreset(
            id = "tiktok",
            packageName = "com.zhiliaoapp.musically",
            nameEn = "TikTok",
            nameAr = "تيك توك",
            url = "https://www.tiktok.com",
            accentColorHex = 0xFF00D4C8,
            symbol = "TK",
        ),
        WebServicePreset(
            id = "youtube",
            packageName = "com.google.android.youtube",
            nameEn = "YouTube",
            nameAr = "يوتيوب",
            url = "https://m.youtube.com",
            accentColorHex = 0xFFFF0033,
            symbol = "YT",
        ),
        WebServicePreset(
            id = "linkedin",
            packageName = "com.linkedin.android",
            nameEn = "LinkedIn",
            nameAr = "لينكدإن",
            url = "https://www.linkedin.com",
            accentColorHex = 0xFF0A66C2,
            symbol = "in",
        ),
        WebServicePreset(
            id = "github",
            packageName = "com.github.android",
            nameEn = "GitHub",
            nameAr = "جيت هاب",
            url = "https://github.com",
            accentColorHex = 0xFF6E40C9,
            symbol = "GH",
        ),
        WebServicePreset(
            id = "notion",
            packageName = "notion.id",
            nameEn = "Notion",
            nameAr = "نوشن",
            url = "https://www.notion.so",
            accentColorHex = 0xFF475569,
            symbol = "N",
        ),
    )

    val byPackage: Map<String, WebServicePreset> = presets.associateBy { it.packageName }

    // Known packages with strict hardware attestation, Play Integrity, anti-tamper, or financial protection
    private val restrictedPackageKeywords = listOf(
        "bank", "pay", "wallet", "cash", "credit", "finance", "crypto", "binance",
        "coinbase", "paypal", "stripe", "authenticator", "authy", "bitwarden",
        "1password", "keepass", "gov.", ".gov", "nfcpay", "visa", "mastercard",
    )

    private val exactRestrictedPackages = setOf(
        "com.google.android.apps.walletnfcrel",
        "com.google.android.apps.authenticator2",
        "com.paypal.android.p2pmobile",
        "com.revolut.revolut",
        "com.wise.android",
        "com.whatsapp.w4b", // Wait: WhatsApp Business actually has web.whatsapp.com too! Handle below.
        "com.supercell.clashofclans",
        "com.pubg.imobile",
        "com.tencent.ig",
        "com.activision.callofduty.shooter",
    ).minus("com.whatsapp.w4b")

    val accentPalette: List<Long> = listOf(
        0xFF00B8D4, // Electric Cyan
        0xFF00A878, // Signal Emerald
        0xFF2563EB, // Cobalt Blue
        0xFF7C3AED, // Deep Violet
        0xFFE11D48, // Crimson Rose
        0xFFD97706, // Amber Gold
        0xFF0D9488, // Teal Jade
        0xFF475569, // Slate Steel
    )

    fun evaluatePackage(packageName: String, label: String): Triple<CompatibilityTier, String, String> {
        val lowerPkg = packageName.lowercase()
        val lowerLabel = label.lowercase()

        if (packageName == "com.whatsapp.w4b") {
            return Triple(
                CompatibilityTier.WEB_SANDBOX_AND_PROFILE,
                "يدعم العزل عبر مساحة ويب مستقلة (WhatsApp Web) أو ملف العمل الأصلي",
                "Supports isolated Web Sandbox (WhatsApp Web) or native Managed Profile",
            )
        }

        if (byPackage.containsKey(packageName)) {
            return Triple(
                CompatibilityTier.WEB_SANDBOX_AND_PROFILE,
                "متوافق بالكامل: يدعم مساحات ويب معزولة متعددة + ملف العمل الأصلي",
                "Fully compatible: supports multiple isolated Web Sandboxes + OS Managed Profile",
            )
        }

        if (exactRestrictedPackages.contains(packageName) ||
            restrictedPackageKeywords.any { lowerPkg.contains(it) || lowerLabel.contains(it) }
        ) {
            return Triple(
                CompatibilityTier.RESTRICTED_PROTECTED,
                "تطبيق محمي (Play Integrity / مالي / ألعاب بحماية). لا يُنصح بالاستنساخ الافتراضي؛ استخدم ملف العمل الرسمي إن لزم",
                "Protected app (financial / anti-cheat / Play Integrity). Virtual cloning is unsafe; use OS Managed Profile if supported",
            )
        }

        return Triple(
            CompatibilityTier.PROFILE_RECOMMENDED,
            "يدعم التشغيل المعزول عبر ملف العمل (Android Managed Profile) دون Root أو تعديل على APK",
            "Supports native isolation via Android Managed Profile without Root or APK modification",
        )
    }

    fun getPresetUrl(packageName: String): String? {
        if (packageName == "com.whatsapp.w4b") return "https://web.whatsapp.com"
        return byPackage[packageName]?.url
    }
}
