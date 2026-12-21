package com.example.islamic

data class VerifiedDua(
    val id: String,
    val category: String, // "Daily", "Prayer", "Morning & Evening", "Ramadan"
    val titleEn: String,
    val titleBn: String,
    val arabic: String,
    val banglaTransliteration: String,
    val englishTransliteration: String,
    val banglaTranslation: String,
    val englishTranslation: String,
    val reference: String
)

data class NamazLesson(
    val id: String,
    val section: String, // "Wudu", "Rakats", "Steps", "Recitations", "Mistakes"
    val titleEn: String,
    val titleBn: String,
    val summaryEn: String,
    val summaryBn: String,
    val bulletPointsEn: List<String>,
    val bulletPointsBn: List<String>,
    val arabicSnippet: String = "",
    val transliteration: String = ""
)

data class DhikrPreset(
    val id: String,
    val titleEn: String,
    val titleBn: String,
    val arabic: String,
    val defaultTarget: Int
)

/**
 * Verified Islamic supplications, structured Namaz learning curriculum, and authentic Dhikr presets.
 * Content is static and sourced from established Quranic verses and authentic Hadith collections.
 */
object IslamicContent {

    val duaCategories = listOf("All", "Daily", "Prayer", "Morning & Evening", "Ramadan")

    val verifiedDuas: List<VerifiedDua> = listOf(
        VerifiedDua(
            id = "dua_knowledge",
            category = "Daily",
            titleEn = "For Increase in Knowledge",
            titleBn = "জ্ঞান বৃদ্ধির দোয়া",
            arabic = "رَبِّ زِدْنِي عِلْمًا",
            banglaTransliteration = "রব্বি যিদনী ইলমা।",
            englishTransliteration = "Rabbi zidni 'ilma.",
            banglaTranslation = "হে আমার প্রতিপালক! আমার জ্ঞান বৃদ্ধি করে দিন।",
            englishTranslation = "My Lord, increase me in knowledge.",
            reference = "Surah Taha 20:114"
        ),
        VerifiedDua(
            id = "dua_dunya_akhirah",
            category = "Daily",
            titleEn = "Goodness in Both Worlds",
            titleBn = "দুনিয়া ও আখিরাতের কল্যাণের দোয়া",
            arabic = "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ",
            banglaTransliteration = "রব্বানা আতিনা ফিদ্দুনিয়া হাসানাতাঁও ওয়া ফিল আখিরাতি হাসানাতাঁও ওয়া ক্বিনা আযাবান্নার।",
            englishTransliteration = "Rabbana atina fid-dunya hasanatan wa fil-akhirati hasanatan wa qina 'adhaban-nar.",
            banglaTranslation = "হে আমাদের প্রতিপালক! আমাদেরকে দুনিয়াতে কল্যাণ দান করুন এবং আখিরাতেও কল্যাণ দান করুন, আর আমাদেরকে জাহান্নামের শাস্তি থেকে রক্ষা করুন।",
            englishTranslation = "Our Lord, grant us good in this world and good in the Hereafter, and protect us from the punishment of the Fire.",
            reference = "Surah Al-Baqarah 2:201"
        ),
        VerifiedDua(
            id = "dua_before_prayer",
            category = "Prayer",
            titleEn = "Opening Supplication (Thana)",
            titleBn = "নামাজ শুরুর দোয়া (সানা)",
            arabic = "سُبْحَانَكَ اللَّهُمَّ وَبِحَمْدِكَ، وَتَبَارَكَ اسْمُكَ، وَتَعَالَى جَدُّكَ، وَلَا إِلَهَ غَيْرُكَ",
            banglaTransliteration = "সুবহানাকাল্লাহুম্মা ওয়া বিহামদিকা ওয়া তাবারাকাসমুকা ওয়া তা'আলা জাদ্দুকা ওয়া লা ইলাহা গাইরুক।",
            englishTransliteration = "Subhanakallahumma wa bihamdika, wa tabarakasmuka, wa ta'ala jadduka, wa la ilaha ghairuk.",
            banglaTranslation = "হে আল্লাহ! আপনি পবিত্র এবং আপনারই প্রশংসা। আপনার নাম বরকতময়, আপনার মর্যাদা সুউচ্চ এবং আপনি ছাড়া কোনো সত্য উপাস্য নেই।",
            englishTranslation = "Glory be to You, O Allah, and praise be to You. Blessed is Your Name, exalted is Your Majesty, and there is no deity worthy of worship except You.",
            reference = "Sunan Abi Dawud 776"
        ),
        VerifiedDua(
            id = "dua_after_prayer",
            category = "Prayer",
            titleEn = "Seeking Peace After Salam",
            titleBn = "সালাম ফিরানোর পরের দোয়া",
            arabic = "أَسْتَغْفِرُ اللَّهَ (ثَلَاثًا) اللَّهُمَّ أَنْتَ السَّلَامُ وَمِنْكَ السَّلَامُ تَبَارَكْتَ يَا ذَا الْجَلَالِ وَالْإِكْرَامِ",
            banglaTransliteration = "আস্তাগফিরুল্লাহ (৩ বার)। আল্লাহুম্মা আন্তাস সালাম ওয়া মিনকাস সালাম, তাবারাকতা ইয়া যাল জালালি ওয়াল ইকরাম।",
            englishTransliteration = "Astaghfirullah (3x). Allahumma Antas-Salam wa minkas-salam, tabarakta ya Dhal-Jalali wal-Ikram.",
            banglaTranslation = "আমি আল্লাহর কাছে ক্ষমা প্রার্থনা করছি (৩ বার)। হে আল্লাহ! আপনি শান্তিদাতা এবং আপনার পক্ষ থেকেই শান্তি আসে। হে মহিমান্বিত ও সম্মানিত, আপনি অতি বরকতময়।",
            englishTranslation = "I seek the forgiveness of Allah (3x). O Allah, You are Peace and from You comes peace. Blessed are You, O Possessor of Majesty and Honor.",
            reference = "Sahih Muslim 591"
        ),
        VerifiedDua(
            id = "dua_after_wudu",
            category = "Prayer",
            titleEn = "After Completing Wudu",
            titleBn = "ওযু শেষ করার দোয়া",
            arabic = "أَشْهَدُ أَنْ لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، وَأَشْهَدُ أَنَّ مُحَمَّدًا عَبْدُهُ وَرَسُولُهُ",
            banglaTransliteration = "আশহাদু আল্লা ইলাহা ইল্লাল্লাহু ওয়াহদাহু লা শারীকা লাহু ওয়া আশহাদু আন্না মুহাম্মাদান আবদুহু ওয়া রাসূলুহু।",
            englishTransliteration = "Ashhadu an la ilaha illallahu wahdahu la sharika lahu, wa ashhadu anna Muhammadan 'abduhu wa rasuluhu.",
            banglaTranslation = "আমি সাক্ষ্য দিচ্ছি যে, আল্লাহ ছাড়া কোনো সত্য উপাস্য নেই, তিনি এক, তাঁর কোনো শরীক নেই এবং আমি আরও সাক্ষ্য দিচ্ছি যে, মুহাম্মদ (সা.) তাঁর বান্দা ও রাসূল।",
            englishTranslation = "I bear witness that there is none worthy of worship except Allah alone without partner, and I bear witness that Muhammad is His servant and Messenger.",
            reference = "Sahih Muslim 234"
        ),
        VerifiedDua(
            id = "dua_morning_protection",
            category = "Morning & Evening",
            titleEn = "Morning & Evening Protection",
            titleBn = "সকাল ও সন্ধ্যার নিরাপত্তার দোয়া",
            arabic = "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ",
            banglaTransliteration = "বিসমিল্লাহিল্লাযী লা ইয়াদুররু মা'আসমিহি শাইউন ফিল আরদি ওয়া লা ফিস সামা-ই ওয়া হুওয়াস সামীউল আলীম।",
            englishTransliteration = "Bismillahilladhi la yadurru ma'asmihi shay'un fil-ardi wa la fis-sama'i wa Huwas-Sami'ul-'Alim.",
            banglaTranslation = "আল্লাহর নামে (শুরু করছি), যাঁর নামের বরকতে আসমান ও যমিনের কোনো কিছুই কোনো ক্ষতি করতে পারে না। তিনি সর্বশ্রোতা ও সর্বজ্ঞ।",
            englishTranslation = "In the Name of Allah, with Whose Name nothing on earth or in heaven can cause harm, and He is the All-Hearing, the All-Knowing.",
            reference = "Sunan Abi Dawud 5088 (Recite 3x)"
        ),
        VerifiedDua(
            id = "dua_morning_beneficial",
            category = "Morning & Evening",
            titleEn = "Beneficial Knowledge & Provision",
            titleBn = "উপকারী জ্ঞান ও হালাল রিযিকের দোয়া",
            arabic = "اللَّهُمَّ إِنِّي أَسْأَلُكَ عِلْمًا نَافِعًا، وَرِزْقًا طَيِّبًا، وَعَمَلًا مُتَقَبَّلًا",
            banglaTransliteration = "আল্লাহুম্মা ইন্নী আসআলুকা ইলমান নাফি'আন, ওয়া রিযক্বান ত্বায়্যিবান, ওয়া আমালান মুতাক্বাব্বালান।",
            englishTransliteration = "Allahumma inni as'aluka 'ilman nafi'an, wa rizqan tayyiban, wa 'amalan mutaqabbalan.",
            banglaTranslation = "হে আল্লাহ! আমি আপনার নিকট উপকারী জ্ঞান, পবিত্র রিযিক এবং কবুলযোগ্য নেক আমল প্রার্থনা করছি।",
            englishTranslation = "O Allah, I ask You for beneficial knowledge, goodly provision, and deeds that are accepted.",
            reference = "Sunan Ibn Majah 925 (After Fajr)"
        ),
        VerifiedDua(
            id = "dua_iftar",
            category = "Ramadan",
            titleEn = "Dua Upon Breaking Fast (Iftar)",
            titleBn = "ইফতারের দোয়া",
            arabic = "ذَهَبَ الظَّمَأُ وَابْتَلَّتِ الْعُرُوقُ، وَثَبَتَ الْأَجْرُ إِنْ شَاءَ اللَّهُ",
            banglaTransliteration = "যাহাবায যামা-উ ওয়াবতাল্লাতিল উরূক্বু, ওয়া ছাবাতাল আজরু ইনশা-আল্লাহ।",
            englishTransliteration = "Dhahaba al-zama'u wabtallatil-'uruqu wa thabatal-ajru in sha' Allah.",
            banglaTranslation = "পিপাসা দূর হলো, শিরা-উপশিরা সিক্ত হলো এবং ইনশাআল্লাহ প্রতিদান নির্ধারিত হলো।",
            englishTranslation = "The thirst has gone, the veins are moistened, and the reward is confirmed, if Allah wills.",
            reference = "Sunan Abi Dawud 2357"
        ),
        VerifiedDua(
            id = "dua_laylatul_qadr",
            category = "Ramadan",
            titleEn = "Dua for Laylatul Qadr",
            titleBn = "লাইলাতুল কদরের দোয়া",
            arabic = "اللَّهُمَّ إِنَّكَ عَفُوٌّ تُحِبُّ الْعَفْوَ فَاعْفُ عَنِّي",
            banglaTransliteration = "আল্লাহুম্মা ইন্নাকা আফুউউন তুহিব্বুল আফওয়া ফা'ফু আন্নী।",
            englishTransliteration = "Allahumma innaka 'Afuwwun tuhibbul-'afwa fa'fu 'anni.",
            banglaTranslation = "হে আল্লাহ! আপনি ক্ষমাশীল, ক্ষমা করতে ভালোবাসেন; অতএব আমাকে ক্ষমা করে দিন।",
            englishTranslation = "O Allah, You are Most Forgiving and You love forgiveness, so forgive me.",
            reference = "Jami' at-Tirmidhi 3513"
        ),
        VerifiedDua(
            id = "dua_leaving_home",
            category = "Daily",
            titleEn = "When Leaving Home",
            titleBn = "ঘর থেকে বের হওয়ার দোয়া",
            arabic = "بِسْمِ اللَّهِ تَوَكَّلْتُ عَلَى اللَّهِ، لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ",
            banglaTransliteration = "বিসমিল্লাহি তাওয়াক্কালতু আলাল্লাহি, লা হাওলা ওয়া লা কুওয়াতা ইল্লা বিল্লাহ।",
            englishTransliteration = "Bismillahi tawakkaltu 'alallah, la hawla wa la quwwata illa billah.",
            banglaTranslation = "আল্লাহর নামে বের হচ্ছি, আল্লাহর উপরই ভরসা করলাম। আল্লাহর সাহায্য ছাড়া কোনো শক্তি ও সামর্থ্য নেই।",
            englishTranslation = "In the Name of Allah, I place my trust in Allah; there is no might nor power except through Allah.",
            reference = "Sunan Abi Dawud 5095"
        )
    )

    val namazSections = listOf("Wudu", "Rakats", "Steps", "Recitations", "Mistakes")

    val namazLessons: List<NamazLesson> = listOf(
        NamazLesson(
            id = "wudu_steps",
            section = "Wudu",
            titleEn = "Step-by-Step Wudu (Ablution)",
            titleBn = "সঠিক নিয়মে ওযু করার পদ্ধতি",
            summaryEn = "Purification required before every Salah, containing 4 Fard (obligatory) acts and key Sunnah steps.",
            summaryBn = "নামাজের পূর্বে পবিত্রতা অর্জনের জন্য ৪টি ফরজ ও সুন্নত নিয়ম অনুসরণ করুন।",
            bulletPointsEn = listOf(
                "Make Niyyah (intention) in your heart and say Bismillah.",
                "Wash both hands up to the wrists 3 times, cleaning between fingers.",
                "Rinse the mouth thoroughly 3 times (using miswak if available).",
                "Sniff water gently into the nostrils and blow it out 3 times.",
                "FARD: Wash the entire face from hairline to chin, ear to ear (3x).",
                "FARD: Wash both arms including the elbows thoroughly, right then left (3x).",
                "FARD: Wipe the head (Masah) with wet hands once, then wipe inside/behind ears.",
                "FARD: Wash both feet including the ankles thoroughly, right then left (3x)."
            ),
            bulletPointsBn = listOf(
                "অন্তরে নিয়ত করুন এবং 'বিসমিল্লাহ' বলে শুরু করুন।",
                "উভয় হাত কব্জি পর্যন্ত ৩ বার ভালোভাবে ধৌত করুন।",
                "৩ বার ভালোভাবে কুলি করুন।",
                "৩ বার নাকে পানি দিয়ে পরিষ্কার করুন।",
                "ফরজ: কপালের চুলের গোড়া থেকে থুতনির নিচ এবং এক কান থেকে অন্য কান পর্যন্ত মুখমণ্ডল ৩ বার ধৌত করুন।",
                "ফরজ: উভয় হাত কনুইসহ ৩ বার ধৌত করুন (প্রথমে ডান, পরে বাম)।",
                "ফরজ: ভেজা হাতে মাথা মাসেহ করুন এবং কান পরিষ্কার করুন।",
                "ফরজ: উভয় পা টাখনুসহ ৩ বার ধৌত করুন (প্রথমে ডান, পরে বাম)।"
            )
        ),
        NamazLesson(
            id = "rakats_schedule",
            section = "Rakats",
            titleEn = "Five Daily Prayers & Rakats",
            titleBn = "পাঁচ ওয়াক্ত নামাজের রাকাত সংখ্যা",
            summaryEn = "Complete breakdown of Sunnah Mu'akkadah, Fard (obligatory), Sunnah Ghair Mu'akkadah, and Witr rakats.",
            summaryBn = "প্রতিদিনের পাঁচ ওয়াক্ত নামাজের ফরজ, সুন্নত ও বিতর রাকাতের তালিকা।",
            bulletPointsEn = listOf(
                "Fajr: 2 Sunnah Mu'akkadah -> 2 Fard (Total: 4 Rakats).",
                "Dhuhr: 4 Sunnah -> 4 Fard -> 2 Sunnah -> 2 Nafl (Total: 12 Rakats).",
                "Asr: 4 Sunnah Ghair Mu'akkadah -> 4 Fard (Total: 8 Rakats).",
                "Maghrib: 3 Fard -> 2 Sunnah -> 2 Nafl (Total: 7 Rakats).",
                "Isha: 4 Sunnah (optional) -> 4 Fard -> 2 Sunnah -> 2 Nafl -> 3 Witr (Total: 15 Rakats).",
                "Jumu'ah (Friday): Replaces Dhuhr with 4 Sunnah -> 2 Fard (congregation) -> 4 Sunnah -> 2 Sunnah."
            ),
            bulletPointsBn = listOf(
                "ফজর: ২ রাকাত সুন্নত -> ২ রাকাত ফরজ (মোট ৪ রাকাত)।",
                "যোহর: ৪ রাকাত সুন্নত -> ৪ রাকাত ফরজ -> ২ রাকাত সুন্নত -> ২ রাকাত নফল।",
                "আসর: ৪ রাকাত সুন্নত (গাইরে মুআক্কাদা) -> ৪ রাকাত ফরজ।",
                "মাগরিব: ৩ রাকাত ফরজ -> ২ রাকাত সুন্নত -> ২ রাকাত নফল।",
                "ইশা: ৪ রাকাত ফরজ -> ২ রাকাত সুন্নত -> ৩ রাকাত বিতর।",
                "জুমা (শুক্রবার): যোহরের পরিবর্তে জামাতে ২ রাকাত ফরজ ও আগে-পরে সুন্নত।"
            )
        ),
        NamazLesson(
            id = "prayer_postures",
            section = "Steps",
            titleEn = "Core Prayer Postures (Step-by-Step)",
            titleBn = "নামাজের ধারাবাহিক ধাপসমূহ",
            summaryEn = "Perform each posture calmly with Tuma'ninah (tranquility and composure).",
            summaryBn = "ধীরস্থিরভাবে ও একাগ্রতার সাথে নামাজের প্রতিটি রুকন আদায় করুন।",
            bulletPointsEn = listOf(
                "1. Qiyam & Takbirat-ul-Ihram: Face Qiblah, raise hands, say 'Allahu Akbar', fold hands.",
                "2. Recitation: Read Thana, Ta'awwudh, Bismillah, Surah Al-Fatihah, and another Surah.",
                "3. Ruku (Bowing): Say 'Allahu Akbar', bow with straight back, hands on knees. Say 'Subhana Rabbiyal Azim' (3x).",
                "4. Qawmah (Standing): Rise saying 'Sami'Allahu liman hamidah', stand upright saying 'Rabbana wa lakal hamd'.",
                "5. First Sujood: Prostrate on 7 bones (forehead+nose, 2 palms, 2 knees, toes). Say 'Subhana Rabbiyal A'la' (3x).",
                "6. Jalsa (Sitting): Sit calmly between sujoods saying 'Rabbighfir li'. Perform second Sujood.",
                "7. Qa'dah & Tashahhud: Sit in 2nd and final rakat, recite Attahiyyat, Durood Ibrahim, and Dua Masurah.",
                "8. Salam: Turn head right then left saying 'Assalamu Alaikum wa Rahmatullah'."
            ),
            bulletPointsBn = listOf(
                "১. কিয়াম ও তাকবীরে তাহরীমা: কিবলামুখী হয়ে নিয়ত করে 'আল্লাহু আকবার' বলে হাত বাঁধুন।",
                "২. কিরাত: সানা, তাআউয, তাসমিয়া, সূরা ফাতিহা এবং অন্য একটি সূরা পাঠ করুন।",
                "৩. রুকু: 'আল্লাহু আকবার' বলে রুকুতে গিয়ে পিঠ সোজা রাখুন এবং ৩ বার 'সুবহানা রব্বিয়াল আযীম' পড়ুন।",
                "৪. কওমা: 'সামিআল্লাহু লিমান হামিদাহ' বলে সোজা দাঁড়ান ও 'রব্বানা লাকাল হামদ' বলুন।",
                "৫. সিজদা: কপাল, নাক, দুই হাত, দুই হাঁটু ও পায়ের আঙুল মাটিতে রেখে ৩ বার 'সুবহানা রব্বিয়াল আ'লা' পড়ুন।",
                "৬. জলসা: দুই সিজদার মাঝে স্থির হয়ে বসে 'রব্বিগফির লী' পড়ুন, এরপর দ্বিতীয় সিজদা করুন।",
                "৭. বৈঠক ও তাশাহহুদ: আত্তাহিয়্যাতু, দরূদ শরীফ ও দোয়া মাসূরা পাঠ করুন।",
                "৮. সালাম: ডানে ও বামে মুখ ফিরিয়ে 'আসসালামু আলাইকুম ওয়া রাহমাতুল্লাহ' বলে নামাজ শেষ করুন।"
            )
        ),
        NamazLesson(
            id = "prayer_recitations",
            section = "Recitations",
            titleEn = "Essential Prayer Recitations",
            titleBn = "নামাজের প্রয়োজনীয় তাসবিহ ও পাঠ",
            summaryEn = "Core remembrances recited in Ruku, Sujood, and Tashahhud.",
            summaryBn = "রুকু, সিজদা এবং বৈঠকের আবশ্যক তাসবিহ ও তাশাহহুদ।",
            arabicSnippet = "سُبْحَانَ رَبِّيَ الْعَظِيمِ • سُبْحَانَ رَبِّيَ الْأَعْلَى",
            transliteration = "Ruku: Subhana Rabbiyal 'Azim | Sujood: Subhana Rabbiyal A'la",
            bulletPointsEn = listOf(
                "Ruku (3x): Subhana Rabbiyal 'Azim (Glory to my Lord, the Most Great).",
                "Rising from Ruku: Sami'Allahu liman hamidah -> Rabbana wa lakal hamd.",
                "Sujood (3x): Subhana Rabbiyal A'la (Glory to my Lord, the Most High).",
                "Between Sujoods: Rabbighfir li, warhamni (O Lord, forgive me and have mercy on me).",
                "Tashahhud: Attahiyyatu lillahi was-salawatu wat-tayyibat..."
            ),
            bulletPointsBn = listOf(
                "রুকু (৩ বার): সুবহানা রব্বিয়াল আযীম (মহান প্রতিপালকের পবিত্রতা ঘোষণা করছি)।",
                "রুকু থেকে উঠে: সামিআল্লাহু লিমান হামিদাহ -> রব্বানা ওয়া লাকাল হামদ।",
                "সিজদা (৩ বার): সুবহানা রব্বিয়াল আ'লা (সর্বোচ্চ প্রতিপালকের পবিত্রতা ঘোষণা করছি)।",
                "দুই সিজদার মাঝে: রব্বিগফির লী (হে আমার প্রতিপালক, আমাকে ক্ষমা করুন)।",
                "তাশাহহুদ: আত্তাহিয়্যাতু লিল্লাহি ওয়াস-সালাওয়াতু ওয়াত-ত্বায়্যিবাত..."
            )
        ),
        NamazLesson(
            id = "common_mistakes",
            section = "Mistakes",
            titleEn = "Common Mistakes to Avoid",
            titleBn = "নামাজে সাধারণ ভুলসমূহ যা এড়িয়ে চলবেন",
            summaryEn = "Small corrections that significantly improve the validity and Khushu (humility) of Salah.",
            summaryBn = "নামাজের শুদ্ধতা ও খুশু-খুজু বাড়াতে নিচের ভুলগুলো থেকে বিরত থাকুন।",
            bulletPointsEn = listOf(
                "Rushing through Ruku and Sujood without pausing calmly (lack of Tuma'ninah).",
                "Not standing completely upright after Ruku before going into Sujood.",
                "Placing forearms flat on the ground during Sujood instead of keeping elbows raised.",
                "Looking around or upward instead of keeping gaze on the place of Sujood.",
                "Lifting both feet off the ground during Sujood (toes should remain pressed toward Qiblah).",
                "Preceding the Imam in congregational prayer instead of following right after."
            ),
            bulletPointsBn = listOf(
                "রুকু ও সিজদায় ধীরস্থিরভাবে না থেকে তাড়াহুড়ো করা।",
                "রুকু থেকে পুরোপুরি সোজা হয়ে না দাঁড়িয়েই সিজদায় চলে যাওয়া।",
                "সিজদায় কনুই মাটিতে বিছিয়ে দেওয়া (কনুই মাটি থেকে উঁচু রাখা সুন্নত)।",
                "সিজদার স্থানে দৃষ্টি না রেখে এদিক-ওদিক তাকানো।",
                "সিজদার সময় পায়ের আঙুল মাটি থেকে তুলে ফেলা।",
                "জামাতে ইমামের আগেই রুকু বা সিজদায় চলে যাওয়া।"
            )
        )
    )

    val dhikrPresets: List<DhikrPreset> = listOf(
        DhikrPreset("subhanallah", "SubhanAllah", "সুবহানাল্লাহ", "سُبْحَانَ اللَّهِ", 33),
        DhikrPreset("alhamdulillah", "Alhamdulillah", "আলহামদুলিল্লাহ", "الْحَمْدُ لِلَّهِ", 33),
        DhikrPreset("allahuakbar", "Allahu Akbar", "আল্লাহু আকবার", "اللَّهُ أَكْبَرُ", 34),
        DhikrPreset("astaghfirullah", "Astaghfirullah", "আস্তাগফিরুল্লাহ", "أَسْتَغْفِرُ اللَّهَ", 100),
        DhikrPreset("lailaha", "La ilaha illallah", "লা ইলাহা ইল্লাল্লাহ", "لَا إِلَهَ إِلَّا اللَّهُ", 100),
        DhikrPreset("salawat", "Durood / Salawat", "দরূদ শরীফ", "اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ", 100)
    )
}
