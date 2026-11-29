package com.example.data.model

object PrayerLocationsDataProvider {

    val calculationMethods = listOf(
        CalculationMethodInfo(
            id = 5,
            nameArabic = "الهيئة المصرية العامة للمساحة",
            nameEnglish = "Egyptian General Authority of Survey",
            description = "تعتمد زاوية 19.5° للفجر و 17.5° للعشاء - المعتمدة في مصر وبلاد الشام وشمال إفريقيا"
        ),
        CalculationMethodInfo(
            id = 4,
            nameArabic = "جامعة أم القرى بمكة المكرمة",
            nameEnglish = "Umm Al-Qura University, Makkah",
            description = "تعتمد زاوية 18.5° للفجر و 90 دقيقة بعد المغرب للعشاء (120 في رمضان) - المعتمدة في السعودية والخليج"
        ),
        CalculationMethodInfo(
            id = 3,
            nameArabic = "رابطة العالم الإسلامي",
            nameEnglish = "Muslim World League",
            description = "تعتمد زاوية 18° للفجر و 17° للعشاء - شائعة في أوروبا وأجزاء من آسيا وأمريكا"
        ),
        CalculationMethodInfo(
            id = 8,
            nameArabic = "دائرة الشؤون الإسلامية بدبي",
            nameEnglish = "Gulf 90 Minutes / Dubai",
            description = "تعتمد زاوية 18.2° للفجر و 90 دقيقة للعشاء - المعتمدة في الإمارات وسلطنة عمان"
        ),
        CalculationMethodInfo(
            id = 2,
            nameArabic = "الجمعية الإسلامية لأمريكا الشمالية (ISNA)",
            nameEnglish = "Islamic Society of North America",
            description = "تعتمد زاوية 15° للفجر و 15° للعشاء - شائعة في الولايات المتحدة وكندا"
        ),
        CalculationMethodInfo(
            id = 1,
            nameArabic = "جامعة العلوم الإسلامية بكراتشي",
            nameEnglish = "University of Islamic Sciences, Karachi",
            description = "تعتمد زاوية 18° للفجر و 18° للعشاء - المعتمدة في باكستان والهند وبنغلاديش"
        ),
        CalculationMethodInfo(
            id = 13,
            nameArabic = "رئاسة الشؤون الدينية بتركيا (Diyanet)",
            nameEnglish = "Diyanet İşleri Başkanlığı, Turkey",
            description = "التقويم الرسمي المعتمد في تركيا ودول البلقان"
        ),
        CalculationMethodInfo(
            id = 12,
            nameArabic = "اتحاد المنظمات الإسلامية بفرنسا",
            nameEnglish = "Union des Organisations Islamiques de France",
            description = "تعتمد زاوية 12° للفجر و 12° للعشاء - فرنسا وغرب أوروبا"
        ),
        CalculationMethodInfo(
            id = 7,
            nameArabic = "معهد الجيوفيزياء بجامعة طهران",
            nameEnglish = "Institute of Geophysics, University of Tehran",
            description = "تعتمد زاوية 17.7° للفجر و 14° للعشاء"
        )
    )

    val juristicSchools = listOf(
        JuristicSchoolInfo(
            id = 0,
            nameArabic = "جمهور الفقهاء (الشافعي، المالكي، الحنبلي)",
            nameEnglish = "Standard (Shafi'i, Maliki, Hanbali)",
            description = "يدخل وقت العصر عندما يصبح ظل الشيء مثله بعد زوال الشمس"
        ),
        JuristicSchoolInfo(
            id = 1,
            nameArabic = "المذهب الحنفي",
            nameEnglish = "Hanafi",
            description = "يدخل وقت العصر عندما يصبح ظل الشيء مثليه بعد زوال الشمس"
        )
    )

    val countries = listOf(
        CountryInfo(
            id = "EG",
            nameArabic = "مصر",
            nameEnglish = "Egypt",
            flagEmoji = "🇪🇬",
            defaultMethodId = 5,
            cities = listOf(
                CityInfo("cairo", "القاهرة", "Cairo", 30.0444, 31.2357, "Africa/Cairo"),
                CityInfo("alexandria", "الإسكندرية", "Alexandria", 31.2001, 29.9187, "Africa/Cairo"),
                CityInfo("giza", "الجيزة", "Giza", 30.0131, 31.2089, "Africa/Cairo"),
                CityInfo("mansoura", "المنصورة", "Mansoura", 31.0409, 31.3785, "Africa/Cairo"),
                CityInfo("tanta", "طنطا", "Tanta", 30.7865, 31.0004, "Africa/Cairo"),
                CityInfo("portsaid", "بورسعيد", "Port Said", 31.2653, 32.3019, "Africa/Cairo"),
                CityInfo("suez", "السويس", "Suez", 29.9668, 32.5498, "Africa/Cairo"),
                CityInfo("ismailia", "الإسماعيلية", "Ismailia", 30.5965, 32.2715, "Africa/Cairo"),
                CityInfo("asyut", "أسيوط", "Asyut", 27.1783, 31.1859, "Africa/Cairo"),
                CityInfo("sohag", "سوهاج", "Sohag", 26.5569, 31.6948, "Africa/Cairo"),
                CityInfo("qena", "قنا", "Qena", 26.1551, 32.7160, "Africa/Cairo"),
                CityInfo("luxor", "الأقصر", "Luxor", 25.6872, 32.6396, "Africa/Cairo"),
                CityInfo("aswan", "أسوان", "Aswan", 24.0889, 32.8998, "Africa/Cairo"),
                CityInfo("sharm", "شرم الشيخ", "Sharm El Sheikh", 27.9158, 34.3299, "Africa/Cairo"),
                CityInfo("hurghada", "الغردقة", "Hurghada", 27.2579, 33.8116, "Africa/Cairo"),
                CityInfo("fayoum", "الفيوم", "Fayoum", 29.3084, 30.8428, "Africa/Cairo"),
                CityInfo("minya", "المنيا", "Minya", 28.0871, 30.7618, "Africa/Cairo"),
                CityInfo("matruh", "مرسى مطروح", "Marsa Matruh", 31.3543, 27.2373, "Africa/Cairo"),
                CityInfo("arish", "العريش", "Arish", 31.1316, 33.7984, "Africa/Cairo")
            )
        ),
        CountryInfo(
            id = "SA",
            nameArabic = "المملكة العربية السعودية",
            nameEnglish = "Saudi Arabia",
            flagEmoji = "🇸🇦",
            defaultMethodId = 4,
            cities = listOf(
                CityInfo("makkah", "مكة المكرمة", "Makkah", 21.3891, 39.8579, "Asia/Riyadh"),
                CityInfo("madinah", "المدينة المنورة", "Madinah", 24.5247, 39.5692, "Asia/Riyadh"),
                CityInfo("riyadh", "الرياض", "Riyadh", 24.7136, 46.6753, "Asia/Riyadh"),
                CityInfo("jeddah", "جدة", "Jeddah", 21.5433, 39.1728, "Asia/Riyadh"),
                CityInfo("dammam", "الدمام", "Dammam", 26.4207, 50.0888, "Asia/Riyadh"),
                CityInfo("khobar", "الخبر", "Khobar", 26.2172, 50.1971, "Asia/Riyadh"),
                CityInfo("taif", "الطائف", "Taif", 21.4373, 40.5127, "Asia/Riyadh"),
                CityInfo("tabuk", "تبوك", "Tabuk", 28.3835, 36.5662, "Asia/Riyadh"),
                CityInfo("abha", "أبها", "Abha", 18.2164, 42.5053, "Asia/Riyadh"),
                CityInfo("buraidah", "بريدة", "Buraidah", 26.3260, 43.9750, "Asia/Riyadh"),
                CityInfo("hail", "حائل", "Hail", 27.5114, 41.7208, "Asia/Riyadh"),
                CityInfo("najran", "نجران", "Najran", 17.4924, 44.1277, "Asia/Riyadh"),
                CityInfo("jazan", "جازان", "Jazan", 16.8894, 42.5511, "Asia/Riyadh"),
                CityInfo("yanbu", "ينبع", "Yanbu", 24.0891, 38.0637, "Asia/Riyadh"),
                CityInfo("ahsa", "الأحساء", "Al Ahsa", 25.3835, 49.5862, "Asia/Riyadh")
            )
        ),
        CountryInfo(
            id = "AE",
            nameArabic = "الإمارات العربية المتحدة",
            nameEnglish = "United Arab Emirates",
            flagEmoji = "🇦🇪",
            defaultMethodId = 8,
            cities = listOf(
                CityInfo("dubai", "دبي", "Dubai", 25.2048, 55.2708, "Asia/Dubai"),
                CityInfo("abudhabi", "أبوظبي", "Abu Dhabi", 24.4539, 54.3773, "Asia/Dubai"),
                CityInfo("sharjah", "الشارقة", "Sharjah", 25.3463, 55.4209, "Asia/Dubai"),
                CityInfo("ajman", "عجمان", "Ajman", 25.4052, 55.5136, "Asia/Dubai"),
                CityInfo("rak", "رأس الخيمة", "Ras Al Khaimah", 25.7895, 55.9432, "Asia/Dubai"),
                CityInfo("fujairah", "الفجيرة", "Fujairah", 25.1288, 56.3265, "Asia/Dubai"),
                CityInfo("alain", "العين", "Al Ain", 24.2075, 55.7447, "Asia/Dubai")
            )
        ),
        CountryInfo(
            id = "KW",
            nameArabic = "الكويت",
            nameEnglish = "Kuwait",
            flagEmoji = "🇰🇼",
            defaultMethodId = 4,
            cities = listOf(
                CityInfo("kuwaitcity", "مدينة الكويت", "Kuwait City", 29.3759, 47.9774, "Asia/Kuwait"),
                CityInfo("hawalli", "حولي", "Hawalli", 29.3328, 48.0282, "Asia/Kuwait"),
                CityInfo("ahmadi", "الأحمدي", "Al Ahmadi", 29.0769, 48.0839, "Asia/Kuwait"),
                CityInfo("farwaniya", "الفروانية", "Al Farwaniyah", 29.2784, 47.9585, "Asia/Kuwait"),
                CityInfo("jahra", "الجهراء", "Al Jahra", 29.3375, 47.6581, "Asia/Kuwait")
            )
        ),
        CountryInfo(
            id = "QA",
            nameArabic = "قطر",
            nameEnglish = "Qatar",
            flagEmoji = "🇶🇦",
            defaultMethodId = 4,
            cities = listOf(
                CityInfo("doha", "الدوحة", "Doha", 25.2854, 51.5310, "Asia/Qatar"),
                CityInfo("rayyan", "الريان", "Al Rayyan", 25.2919, 51.4244, "Asia/Qatar"),
                CityInfo("wakrah", "الوكرة", "Al Wakrah", 25.1768, 51.6048, "Asia/Qatar"),
                CityInfo("khor", "الخور", "Al Khor", 25.6839, 51.5058, "Asia/Qatar")
            )
        ),
        CountryInfo(
            id = "BH",
            nameArabic = "البحرين",
            nameEnglish = "Bahrain",
            flagEmoji = "🇧🇭",
            defaultMethodId = 4,
            cities = listOf(
                CityInfo("manama", "المنامة", "Manama", 26.2285, 50.5860, "Asia/Bahrain"),
                CityInfo("muharraq", "المحرق", "Muharraq", 26.2572, 50.6119, "Asia/Bahrain"),
                CityInfo("riffa", "الرفاع", "Riffa", 26.1300, 50.5550, "Asia/Bahrain")
            )
        ),
        CountryInfo(
            id = "OM",
            nameArabic = "سلطنة عمان",
            nameEnglish = "Oman",
            flagEmoji = "🇴🇲",
            defaultMethodId = 8,
            cities = listOf(
                CityInfo("muscat", "مسقط", "Muscat", 23.5880, 58.3829, "Asia/Muscat"),
                CityInfo("salalah", "صلالة", "Salalah", 17.0151, 54.0924, "Asia/Muscat"),
                CityInfo("sohar", "صحار", "Sohar", 24.3644, 56.7468, "Asia/Muscat"),
                CityInfo("nizwa", "نزوى", "Nizwa", 22.9333, 57.5333, "Asia/Muscat")
            )
        ),
        CountryInfo(
            id = "JO",
            nameArabic = "الأردن",
            nameEnglish = "Jordan",
            flagEmoji = "🇯🇴",
            defaultMethodId = 5,
            cities = listOf(
                CityInfo("amman", "عمّان", "Amman", 31.9454, 35.9284, "Asia/Amman"),
                CityInfo("irbid", "إربد", "Irbid", 32.5568, 35.8469, "Asia/Amman"),
                CityInfo("zarqa", "الزرقاء", "Zarqa", 32.0728, 36.0880, "Asia/Amman"),
                CityInfo("aqaba", "العقبة", "Aqaba", 29.5321, 35.0063, "Asia/Amman"),
                CityInfo("salt", "السلط", "Salt", 32.0392, 35.7272, "Asia/Amman")
            )
        ),
        CountryInfo(
            id = "PS",
            nameArabic = "فلسطين",
            nameEnglish = "Palestine",
            flagEmoji = "🇵🇸",
            defaultMethodId = 5,
            cities = listOf(
                CityInfo("jerusalem", "القدس الشريف", "Jerusalem", 31.7683, 35.2137, "Asia/Jerusalem"),
                CityInfo("gaza", "غزة", "Gaza", 31.5017, 34.4668, "Asia/Gaza"),
                CityInfo("ramallah", "رام الله", "Ramallah", 31.9038, 35.2034, "Asia/Hebron"),
                CityInfo("hebron", "الخليل", "Hebron", 31.5326, 35.0998, "Asia/Hebron"),
                CityInfo("nablus", "نابلس", "Nablus", 32.2211, 35.2544, "Asia/Hebron"),
                CityInfo("jenin", "جنين", "Jenin", 32.4573, 35.2979, "Asia/Hebron")
            )
        ),
        CountryInfo(
            id = "IQ",
            nameArabic = "العراق",
            nameEnglish = "Iraq",
            flagEmoji = "🇮🇶",
            defaultMethodId = 5,
            cities = listOf(
                CityInfo("baghdad", "بغداد", "Baghdad", 33.3152, 44.3661, "Asia/Baghdad"),
                CityInfo("basra", "البصرة", "Basra", 30.5081, 47.7835, "Asia/Baghdad"),
                CityInfo("mosul", "الموصل", "Mosul", 36.3400, 43.1300, "Asia/Baghdad"),
                CityInfo("erbil", "أربيل", "Erbil", 36.1901, 44.0091, "Asia/Baghdad"),
                CityInfo("najaf", "النجف الأشرف", "Najaf", 32.0000, 44.3333, "Asia/Baghdad"),
                CityInfo("karbala", "كربلاء المقدسة", "Karbala", 32.6160, 44.0249, "Asia/Baghdad")
            )
        ),
        CountryInfo(
            id = "SY",
            nameArabic = "سوريا",
            nameEnglish = "Syria",
            flagEmoji = "🇸🇾",
            defaultMethodId = 5,
            cities = listOf(
                CityInfo("damascus", "دمشق", "Damascus", 33.5138, 36.2765, "Asia/Damascus"),
                CityInfo("aleppo", "حلب", "Aleppo", 36.2021, 37.1343, "Asia/Damascus"),
                CityInfo("homs", "حمص", "Homs", 34.7324, 36.7137, "Asia/Damascus"),
                CityInfo("latakia", "اللاذقية", "Latakia", 35.5317, 35.7900, "Asia/Damascus"),
                CityInfo("hama", "حماة", "Hama", 35.1318, 36.7578, "Asia/Damascus")
            )
        ),
        CountryInfo(
            id = "LB",
            nameArabic = "لبنان",
            nameEnglish = "Lebanon",
            flagEmoji = "🇱🇧",
            defaultMethodId = 5,
            cities = listOf(
                CityInfo("beirut", "بيروت", "Beirut", 33.8938, 35.5018, "Asia/Beirut"),
                CityInfo("tripoli", "طرابلس", "Tripoli", 34.4367, 35.8497, "Asia/Beirut"),
                CityInfo("sidon", "صيدا", "Sidon", 33.5631, 35.3689, "Asia/Beirut")
            )
        ),
        CountryInfo(
            id = "MA",
            nameArabic = "المغرب",
            nameEnglish = "Morocco",
            flagEmoji = "🇲🇦",
            defaultMethodId = 3,
            cities = listOf(
                CityInfo("rabat", "الرباط", "Rabat", 34.0209, -6.8416, "Africa/Casablanca"),
                CityInfo("casablanca", "الدار البيضاء", "Casablanca", 33.5731, -7.5898, "Africa/Casablanca"),
                CityInfo("marrakech", "مراكش", "Marrakech", 31.6295, -7.9811, "Africa/Casablanca"),
                CityInfo("fez", "فاس", "Fez", 34.0181, -5.0078, "Africa/Casablanca"),
                CityInfo("tangier", "طنجة", "Tangier", 35.7595, -5.8340, "Africa/Casablanca"),
                CityInfo("agadir", "أكادير", "Agadir", 30.4278, -9.5981, "Africa/Casablanca")
            )
        ),
        CountryInfo(
            id = "DZ",
            nameArabic = "الجزائر",
            nameEnglish = "Algeria",
            flagEmoji = "🇩🇿",
            defaultMethodId = 3,
            cities = listOf(
                CityInfo("algiers", "الجزائر العاصمة", "Algiers", 36.7538, 3.0588, "Africa/Algiers"),
                CityInfo("oran", "وهران", "Oran", 35.6987, -0.6349, "Africa/Algiers"),
                CityInfo("constantine", "قسنطينة", "Constantine", 36.3650, 6.6147, "Africa/Algiers"),
                CityInfo("annaba", "عنابة", "Annaba", 36.9000, 7.7667, "Africa/Algiers"),
                CityInfo("setif", "سطيف", "Setif", 36.1900, 5.4100, "Africa/Algiers")
            )
        ),
        CountryInfo(
            id = "TN",
            nameArabic = "تونس",
            nameEnglish = "Tunisia",
            flagEmoji = "🇹🇳",
            defaultMethodId = 3,
            cities = listOf(
                CityInfo("tunis", "تونس العاصمة", "Tunis", 36.8065, 10.1815, "Africa/Tunis"),
                CityInfo("sfax", "صفاقس", "Sfax", 34.7406, 10.7603, "Africa/Tunis"),
                CityInfo("sousse", "سوسة", "Sousse", 35.8256, 10.6369, "Africa/Tunis"),
                CityInfo("kairouan", "القيروان", "Kairouan", 35.6781, 10.0963, "Africa/Tunis"),
                CityInfo("bizerte", "بنزرت", "Bizerte", 37.2744, 9.8739, "Africa/Tunis")
            )
        ),
        CountryInfo(
            id = "LY",
            nameArabic = "ليبيا",
            nameEnglish = "Libya",
            flagEmoji = "🇱🇾",
            defaultMethodId = 5,
            cities = listOf(
                CityInfo("tripoli_ly", "طرابلس الغرب", "Tripoli", 32.8872, 13.1913, "Africa/Tripoli"),
                CityInfo("benghazi", "بنغازي", "Benghazi", 32.1167, 20.0667, "Africa/Tripoli"),
                CityInfo("misrata", "مصراتة", "Misrata", 32.3754, 15.0925, "Africa/Tripoli")
            )
        ),
        CountryInfo(
            id = "SD",
            nameArabic = "السودان",
            nameEnglish = "Sudan",
            flagEmoji = "🇸🇩",
            defaultMethodId = 5,
            cities = listOf(
                CityInfo("khartoum", "الخرطوم", "Khartoum", 15.5007, 32.5599, "Africa/Khartoum"),
                CityInfo("omdurman", "أم درمان", "Omdurman", 15.6500, 32.4833, "Africa/Khartoum"),
                CityInfo("portsudan", "بورتسودان", "Port Sudan", 19.6167, 37.2167, "Africa/Khartoum")
            )
        ),
        CountryInfo(
            id = "YE",
            nameArabic = "اليمن",
            nameEnglish = "Yemen",
            flagEmoji = "🇾🇪",
            defaultMethodId = 4,
            cities = listOf(
                CityInfo("sanaa", "صنعاء", "Sana'a", 15.3694, 44.1910, "Asia/Aden"),
                CityInfo("aden", "عدن", "Aden", 12.7855, 45.0187, "Asia/Aden"),
                CityInfo("taiz", "تعز", "Taiz", 13.5795, 44.0209, "Asia/Aden"),
                CityInfo("mukalla", "المكلا", "Mukalla", 14.5425, 49.1242, "Asia/Aden")
            )
        ),
        CountryInfo(
            id = "TR",
            nameArabic = "تركيا",
            nameEnglish = "Turkey",
            flagEmoji = "🇹🇷",
            defaultMethodId = 13,
            cities = listOf(
                CityInfo("istanbul", "إسطنبول", "Istanbul", 41.0082, 28.9784, "Europe/Istanbul"),
                CityInfo("ankara", "أنقرة", "Ankara", 39.9334, 32.8597, "Europe/Istanbul"),
                CityInfo("izmir", "إزمير", "Izmir", 38.4237, 27.1428, "Europe/Istanbul"),
                CityInfo("bursa", "بورصة", "Bursa", 40.1885, 29.0610, "Europe/Istanbul")
            )
        ),
        CountryInfo(
            id = "GB",
            nameArabic = "المملكة المتحدة",
            nameEnglish = "United Kingdom",
            flagEmoji = "🇬🇧",
            defaultMethodId = 3,
            cities = listOf(
                CityInfo("london", "لندن", "London", 51.5074, -0.1278, "Europe/London"),
                CityInfo("birmingham", "برمنغهام", "Birmingham", 52.4862, -1.8904, "Europe/London"),
                CityInfo("manchester", "مانشستر", "Manchester", 53.4808, -2.2426, "Europe/London"),
                CityInfo("glasgow", "غلاسكو", "Glasgow", 55.8642, -4.2518, "Europe/London")
            )
        ),
        CountryInfo(
            id = "US",
            nameArabic = "الولايات المتحدة",
            nameEnglish = "United States",
            flagEmoji = "🇺🇸",
            defaultMethodId = 2,
            cities = listOf(
                CityInfo("nyc", "نيويورك", "New York", 40.7128, -74.0060, "America/New_York"),
                CityInfo("washington", "واشنطن", "Washington", 38.9072, -77.0369, "America/New_York"),
                CityInfo("chicago", "شيكاغو", "Chicago", 41.8781, -87.6298, "America/Chicago"),
                CityInfo("houston", "هيوستن", "Houston", 29.7604, -95.3698, "America/Chicago"),
                CityInfo("losangeles", "لوس أنجلوس", "Los Angeles", 34.0522, -118.2437, "America/Los_Angeles")
            )
        ),
        CountryInfo(
            id = "FR",
            nameArabic = "فرنسا",
            nameEnglish = "France",
            flagEmoji = "🇫🇷",
            defaultMethodId = 12,
            cities = listOf(
                CityInfo("paris", "باريس", "Paris", 48.8566, 2.3522, "Europe/Paris"),
                CityInfo("marseille", "مارسيليا", "Marseille", 43.2965, 5.3698, "Europe/Paris"),
                CityInfo("lyon", "ليون", "Lyon", 45.7640, 4.8357, "Europe/Paris")
            )
        ),
        CountryInfo(
            id = "DE",
            nameArabic = "ألمانيا",
            nameEnglish = "Germany",
            flagEmoji = "🇩🇪",
            defaultMethodId = 3,
            cities = listOf(
                CityInfo("berlin", "برلين", "Berlin", 52.5200, 13.4050, "Europe/Berlin"),
                CityInfo("frankfurt", "فرانكفورت", "Frankfurt", 50.1109, 8.6821, "Europe/Berlin"),
                CityInfo("munich", "ميونيخ", "Munich", 48.1351, 11.5820, "Europe/Berlin")
            )
        ),
        CountryInfo(
            id = "CA",
            nameArabic = "كندا",
            nameEnglish = "Canada",
            flagEmoji = "🇨🇦",
            defaultMethodId = 2,
            cities = listOf(
                CityInfo("toronto", "تورونتو", "Toronto", 43.6532, -79.3832, "America/Toronto"),
                CityInfo("montreal", "مونتريال", "Montreal", 45.5017, -73.5673, "America/Toronto"),
                CityInfo("vancouver", "فانكوفر", "Vancouver", 49.2827, -123.1207, "America/Vancouver")
            )
        ),
        CountryInfo(
            id = "AU",
            nameArabic = "أستراليا",
            nameEnglish = "Australia",
            flagEmoji = "🇦🇺",
            defaultMethodId = 3,
            cities = listOf(
                CityInfo("sydney", "سيدني", "Sydney", -33.8688, 151.2093, "Australia/Sydney"),
                CityInfo("melbourne", "ملبورن", "Melbourne", -37.8136, 144.9631, "Australia/Melbourne"),
                CityInfo("perth", "بيرث", "Perth", -31.9505, 115.8605, "Australia/Perth")
            )
        ),
        CountryInfo(
            id = "MY",
            nameArabic = "ماليزيا",
            nameEnglish = "Malaysia",
            flagEmoji = "🇲🇾",
            defaultMethodId = 3,
            cities = listOf(
                CityInfo("kl", "كوالالمبور", "Kuala Lumpur", 3.1390, 101.6869, "Asia/Kuala_Lumpur"),
                CityInfo("penang", "بينانغ", "Penang", 5.4141, 100.3288, "Asia/Kuala_Lumpur")
            )
        ),
        CountryInfo(
            id = "ID",
            nameArabic = "إندونيسيا",
            nameEnglish = "Indonesia",
            flagEmoji = "🇮🇩",
            defaultMethodId = 3,
            cities = listOf(
                CityInfo("jakarta", "جاكرتا", "Jakarta", -6.2088, 106.8456, "Asia/Jakarta"),
                CityInfo("surabaya", "سورابايا", "Surabaya", -7.2575, 112.7521, "Asia/Jakarta")
            )
        ),
        CountryInfo(
            id = "PK",
            nameArabic = "باكستان",
            nameEnglish = "Pakistan",
            flagEmoji = "🇵🇰",
            defaultMethodId = 1,
            cities = listOf(
                CityInfo("islamabad", "إسلام آباد", "Islamabad", 33.6844, 73.0479, "Asia/Karachi"),
                CityInfo("karachi", "كراتشي", "Karachi", 24.8607, 67.0011, "Asia/Karachi"),
                CityInfo("lahore", "لاهور", "Lahore", 31.5204, 74.3587, "Asia/Karachi")
            )
        )
    )

    fun findCountryByEnglishName(name: String): CountryInfo? {
        return countries.find { it.nameEnglish.equals(name, ignoreCase = true) || it.nameArabic.contains(name) }
    }

    fun findCityByEnglishName(country: CountryInfo, name: String): CityInfo? {
        return country.cities.find { it.nameEnglish.equals(name, ignoreCase = true) || it.nameArabic.contains(name) }
    }

    fun getCalculationMethodName(id: Int): String {
        return calculationMethods.find { it.id == id }?.nameArabic ?: "الهيئة المصرية العامة للمساحة"
    }

    fun getJuristicSchoolName(id: Int): String {
        return juristicSchools.find { it.id == id }?.nameArabic ?: "جمهور الفقهاء (الشافعي والمالكي والحنبلي)"
    }
}
