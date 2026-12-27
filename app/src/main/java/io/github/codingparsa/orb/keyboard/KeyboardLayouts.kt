package io.github.codingparsa.orb.keyboard

import kotlin.math.ceil

/**
 * Built-in touch layouts and catalog-language mapping. All data is static and offline; every
 * language code in `catalog.json` resolves to a layout here (enforced by unit tests).
 */
object KeyboardLayouts {
    private val shiftKey = KeySpec("⇧", KeyAction.Shift, weight = 1.5f, modifier = true)
    private val backspaceKey = KeySpec("⌫", KeyAction.Backspace, weight = 1.5f, modifier = true)
    private val narrowBackspaceKey = KeySpec("⌫", KeyAction.Backspace, weight = 1f, modifier = true)

    private val bottomRow: List<KeySpec> = listOf(
        KeySpec("?123", KeyAction.Symbols, weight = 1.5f, modifier = true),
        KeySpec("☺", KeyAction.Emoji, weight = 1f, modifier = true),
        KeySpec("🌐", KeyAction.LanguageSwitch, weight = 1f, modifier = true),
        KeySpec("space", KeyAction.Space, weight = 4f, modifier = true),
        KeySpec(".", KeyAction.Char("."), weight = 1f),
        KeySpec("⏎", KeyAction.Enter, weight = 1.5f, modifier = true),
    )

    private val arrowBackspace = KeySpec("⌫", KeyAction.Backspace, weight = 1.5f, modifier = true)

    /** Gboard-style numeric keypad page: tall operator column, 1-9 grid, right column, bottom row. */
    data class NumericPageSpec(
        val operators: List<String>,
        val rows: List<List<KeySpec>>,
        val bottomRow: List<KeySpec>,
    )

    val symbolsBottomRow: List<KeySpec> get() = symbolsBottomRow(0, "en")

    fun symbolsBottomRow(page: Int, languageCode: String? = "en", localDigits: Boolean = true): List<KeySpec> {
        if (page == 2) return numericPage(languageCode, localDigits).bottomRow
        val profile = symbolProfile(languageCode)
        val lettersLabel = if (profile.arabicScript) "ابپ" else "ABC"
        val commaKey = if (profile.arabicScript) {
            KeySpec("،", KeyAction.Char("،"), weight = 1f, popups = listOf(","))
        } else {
            KeySpec(",", KeyAction.Char(","), weight = 1f)
        }
        val periodKey = KeySpec(".", KeyAction.Char("."), weight = 1f)
        val lettersKey = KeySpec(lettersLabel, KeyAction.Letters, weight = 1.5f, modifier = true)
        val numberPadKey = KeySpec("12\n34", KeyAction.NumberPad, weight = 1f, modifier = true)
        val spaceKey = KeySpec("space", KeyAction.Space, weight = 4f, modifier = true)
        val enterKey = KeySpec("⏎", KeyAction.Enter, weight = 1.5f, modifier = true)
        return if (page == 1) {
            val left = if (profile.arabicScript) "«" else "<"
            val right = if (profile.arabicScript) "»" else ">"
            listOf(
                lettersKey,
                KeySpec(left, KeyAction.Char(left), weight = 1f),
                numberPadKey,
                spaceKey,
                KeySpec(right, KeyAction.Char(right), weight = 1f),
                enterKey,
            )
        } else {
            listOf(lettersKey, commaKey, numberPadKey, spaceKey, periodKey, enterKey)
        }
    }

    val symbolsRows: List<List<KeySpec>> get() = symbolsRows(0, "en", true)

    private data class SymbolProfile(
        val arabicScript: Boolean,
        val localDigits: String,
        val latinDigits: String = "1234567890",
        val spanish: Boolean = false,
        val cyrillicExtra: Boolean = false,
    )

    private fun symbolProfile(languageCode: String?): SymbolProfile {
        val raw = languageCode?.trim()?.lowercase().orEmpty()
        val code = when {
            raw.startsWith("ar") -> "ar"
            raw.startsWith("fa") -> "fa"
            raw.startsWith("ur") -> "ur"
            raw == "ku-sorani" || raw == "ckb" -> "ckb"
            raw.startsWith("es") -> "es"
            raw.startsWith("ru") -> "ru"
            raw.startsWith("uk") -> "uk"
            else -> raw.substringBefore('-').substringBefore('_')
        }
        return when (code) {
            "fa", "ur" -> SymbolProfile(arabicScript = true, localDigits = "۱۲۳۴۵۶۷۸۹۰")
            "ar", "ckb" -> SymbolProfile(arabicScript = true, localDigits = "١٢٣٤٥٦٧٨٩٠")
            "es" -> SymbolProfile(arabicScript = false, localDigits = "1234567890", spanish = true)
            "ru", "uk" -> SymbolProfile(arabicScript = false, localDigits = "1234567890", cyrillicExtra = true)
            else -> SymbolProfile(arabicScript = false, localDigits = "1234567890")
        }
    }

    private fun digitKey(profile: SymbolProfile, useLocalDigits: Boolean, index: Int, weight: Float = 1f): KeySpec {
        val primary = if (useLocalDigits) profile.localDigits else profile.latinDigits
        val alternate = if (useLocalDigits) profile.latinDigits else profile.localDigits
        val ch = primary[index].toString()
        val popups = if (primary != alternate) listOf(alternate[index].toString()) else emptyList()
        return KeySpec(label = ch, action = KeyAction.Char(ch), weight = weight, popups = popups)
    }

    private fun digitKeys(profile: SymbolProfile, useLocalDigits: Boolean): List<KeySpec> =
        (0..9).map { digitKey(profile, useLocalDigits, it) }

    fun symbolsRows(
        page: Int,
        languageCode: String? = "en",
        localDigits: Boolean = true,
    ): List<List<KeySpec>> {
        val profile = symbolProfile(languageCode)
        if (page == 2) return numericPage(languageCode, localDigits).rows
        if (page == 1) {
            val row1 = "~`|•√π÷×§Δ"
            val row2 = if (profile.arabicScript) "£¥$¢^°={}\\" else "£¢€¥^°={}\\"
            val row3 = listOf(
                KeySpec("?123", KeyAction.SymbolsPage, weight = 1.5f, modifier = true),
            ) + charKeys(
                "%©®™✓[]",
                if (profile.arabicScript) mapOf("%" to listOf("٪")) else emptyMap(),
            ) + listOf(arrowBackspace)
            return listOf(
                charKeys(row1, emptyMap()),
                charKeys(row2, emptyMap()),
                row3,
            )
        }
        val row2 = when {
            profile.arabicScript -> "@#؟_&-+()،"
            else -> "@#\$_&-+()/"
        }
        val row3Chars = when {
            profile.arabicScript -> "/«»:؛!؟"
            profile.spanish -> "*\"':;¿¡"
            else -> "*\"':;!?"
        }
        val row3Popups = when {
            profile.arabicScript -> mapOf("؟" to listOf("?"), "،" to listOf(","), "؛" to listOf(";"))
            profile.spanish -> mapOf("¿" to listOf("?"), "¡" to listOf("!"))
            else -> emptyMap()
        }
        return listOf(
            digitKeys(profile, localDigits),
            charKeys(row2, if (profile.arabicScript) mapOf("،" to listOf(",")) else emptyMap()),
            listOf(
                KeySpec("=\\<", KeyAction.SymbolsPage, weight = 1.5f, modifier = true),
            ) + charKeys(row3Chars, row3Popups) + listOf(arrowBackspace),
        )
    }

    fun numericPage(languageCode: String? = "en", localDigits: Boolean = true): NumericPageSpec {
        val profile = symbolProfile(languageCode)
        val numberWeight = 7f / 3f
        val percentKey = KeySpec(
            "%",
            KeyAction.Char("%"),
            weight = 1.5f,
            popups = if (profile.arabicScript) listOf("٪") else emptyList(),
        )
        val rows = listOf(
            listOf(
                digitKey(profile, localDigits, 0, numberWeight),
                digitKey(profile, localDigits, 1, numberWeight),
                digitKey(profile, localDigits, 2, numberWeight),
                percentKey,
            ),
            listOf(
                digitKey(profile, localDigits, 3, numberWeight),
                digitKey(profile, localDigits, 4, numberWeight),
                digitKey(profile, localDigits, 5, numberWeight),
                KeySpec("space", KeyAction.Space, weight = 1.5f, modifier = true),
            ),
            listOf(
                digitKey(profile, localDigits, 6, numberWeight),
                digitKey(profile, localDigits, 7, numberWeight),
                digitKey(profile, localDigits, 8, numberWeight),
                arrowBackspace,
            ),
        )
        val lettersLabel = if (profile.arabicScript) "ابپ" else "ABC"
        val commaKey = if (profile.arabicScript) {
            KeySpec("،", KeyAction.Char("،"), weight = 1f, popups = listOf(","))
        } else {
            KeySpec(",", KeyAction.Char(","), weight = 1f)
        }
        val bottomRow = listOf(
            KeySpec(lettersLabel, KeyAction.Letters, weight = 1.5f, modifier = true),
            commaKey,
            KeySpec("!?#", KeyAction.NumberPad, weight = 4f / 3f, modifier = true),
            digitKey(profile, localDigits, 9, numberWeight),
            KeySpec("=", KeyAction.Char("="), weight = 4f / 3f),
            KeySpec(".", KeyAction.Char("."), weight = 1f),
            KeySpec("⏎", KeyAction.Enter, weight = 1.5f, modifier = true),
        )
        return NumericPageSpec(
            operators = listOf("+", "-", "*", "/"),
            rows = rows,
            bottomRow = bottomRow,
        )
    }

    private val latinPopups: Map<String, List<String>> = mapOf(
        "a" to listOf("à", "á", "â", "ã", "ä", "å", "ā", "ă", "ą", "æ", "ắ", "ằ", "ẳ", "ẵ", "ặ", "ấ", "ầ", "ẩ", "ẫ", "ậ"),
        "c" to listOf("ç", "ć", "ĉ", "ċ", "č"),
        "d" to listOf("ď", "đ", "ð"),
        "e" to listOf("è", "é", "ê", "ë", "ē", "ĕ", "ė", "ę", "ě", "ə", "ế", "ề", "ể", "ễ", "ệ"),
        "g" to listOf("ğ", "ĝ", "ġ", "ģ"),
        "h" to listOf("ĥ", "ħ"),
        "i" to listOf("ì", "í", "î", "ï", "ĩ", "ī", "ĭ", "į", "ı", "ỉ", "ị"),
        "j" to listOf("ĵ"),
        "k" to listOf("ķ"),
        "l" to listOf("ĺ", "ļ", "ľ", "ł"),
        "n" to listOf("ñ", "ń", "ņ", "ň"),
        "o" to listOf("ò", "ó", "ô", "õ", "ö", "ø", "ō", "ŏ", "ő", "œ", "ố", "ồ", "ổ", "ỗ", "ộ", "ớ", "ờ", "ở", "ỡ", "ợ"),
        "r" to listOf("ŕ", "ŗ", "ř"),
        "s" to listOf("ś", "ŝ", "ş", "š", "ș", "ß"),
        "t" to listOf("ţ", "ť", "ț", "þ"),
        "u" to listOf("ù", "ú", "û", "ü", "ũ", "ū", "ŭ", "ů", "ű", "ų", "ứ", "ừ", "ử", "ữ", "ự"),
        "w" to listOf("ŵ"),
        "y" to listOf("ý", "ÿ", "ŷ", "ỷ", "ỹ", "ỵ"),
        "z" to listOf("ź", "ż", "ž"),
    )

    private val cyrillicPopups: Map<String, List<String>> = mapOf(
        "а" to listOf("ә"),
        "е" to listOf("ё", "є"),
        "и" to listOf("і", "ї", "ӣ"),
        "й" to listOf("ј"),
        "г" to listOf("ґ", "ғ", "ѓ"),
        "д" to listOf("ђ"),
        "з" to listOf("ҙ", "ѕ"),
        "к" to listOf("қ", "ќ", "ҡ"),
        "л" to listOf("љ"),
        "н" to listOf("ң", "њ"),
        "о" to listOf("ө"),
        "с" to listOf("ҫ"),
        "у" to listOf("ў", "ү", "ұ", "ӯ"),
        "х" to listOf("һ", "ҳ"),
        "ц" to listOf("ћ", "џ"),
        "ч" to listOf("ҷ"),
        "ж" to listOf("җ"),
    )

    private val arabicPopups: Map<String, List<String>> = mapOf(
        "ا" to listOf("آ", "أ", "إ", "ٱ", "ء"),
        "ب" to listOf("پ"),
        "ت" to listOf("ٹ", "ټ"),
        "ج" to listOf("چ", "ڄ"),
        "ح" to listOf("ځ", "څ"),
        "د" to listOf("ڈ", "ډ", "ڊ"),
        "ر" to listOf("ڑ", "ړ", "ڔ"),
        "ز" to listOf("ژ", "ږ"),
        "س" to listOf("ښ", "ڠ"),
        "ع" to listOf("ۍ"),
        "ف" to listOf("ڤ", "ڦ"),
        "ق" to listOf("ڨ", "ڪ"),
        "ک" to listOf("ك"),
        "ه" to listOf("ة", "ۀ", "ھ"),
        "و" to listOf("ؤ", "ۆ"),
        "ی" to listOf("ي", "ى", "ئ", "ے", "ۍ"),
        "ن" to listOf("ں", "ڼ", "ڽ"),
    )

    private val hebrewPopups: Map<String, List<String>> = emptyMap()

    private val greekPopups: Map<String, List<String>> = mapOf(
        "α" to listOf("ά", "ᾶ", "ᾳ"),
        "ε" to listOf("έ"),
        "η" to listOf("ή", "ῆ", "ῃ"),
        "ι" to listOf("ί", "ϊ", "ΐ", "ῖ"),
        "ο" to listOf("ό"),
        "υ" to listOf("ύ", "ϋ", "ΰ", "ῦ"),
        "ω" to listOf("ώ", "ῶ", "ῳ"),
    )

    private val armenianPopups: Map<String, List<String>> = emptyMap()
    private val georgianPopups: Map<String, List<String>> = emptyMap()

    private val ethiopicPopups: Map<String, List<String>> = run {
        val bases = "ሀለሐመሠረሰሸቀበተቸኀነኘአከኸወዐዘዠየደጀገጠጨጰጸፀፈ"
        bases.associate { base ->
            val cp = base.code
            base.toString() to (1..6).map { (cp + it).toChar().toString() }
        }
    }

    private val hangulPopups: Map<String, List<String>> = mapOf(
        "ㅂ" to listOf("ㅃ"),
        "ㅈ" to listOf("ㅉ"),
        "ㄷ" to listOf("ㄸ"),
        "ㄱ" to listOf("ㄲ"),
        "ㅅ" to listOf("ㅆ"),
    )

    private fun charKeys(chars: String, popups: Map<String, List<String>>): List<KeySpec> =
        chars.filterNot { it.isWhitespace() }.map { ch ->
            val s = ch.toString()
            KeySpec(label = s, action = KeyAction.Char(s), popups = popups[s].orEmpty())
        }

    private fun buildPage(
        chars: String,
        rowWidths: List<Int>,
        popups: Map<String, List<String>>,
    ): List<List<KeySpec>> {
        val clean = chars.filterNot { it.isWhitespace() }
        val rows = ArrayList<List<KeySpec>>(rowWidths.size)
        var index = 0
        for (r in rowWidths.indices) {
            val remaining = clean.length - index
            if (remaining <= 0) break
            val remainingRows = rowWidths.size - r
            val width = rowWidths[r]
            val take = if (remaining >= width) width else ceil(remaining.toDouble() / remainingRows).toInt().coerceAtMost(width)
            val chunk = clean.substring(index, index + take)
            index += take
            rows += charKeys(chunk, popups)
        }
        return rows
    }

    private fun addShiftAndBackspace(
        rows: List<List<KeySpec>>,
        hasShift: Boolean,
    ): List<List<KeySpec>> {
        if (rows.isEmpty()) return rows
        val out = rows.toMutableList()
        val last = out.last().toMutableList()
        if (hasShift) {
            last.add(0, shiftKey)
            last.add(backspaceKey)
        } else {
            last.add(narrowBackspaceKey)
        }
        out[out.lastIndex] = last
        return out
    }

    private fun makeLayout(
        id: String,
        name: String,
        script: Script,
        primary: String,
        rowWidths: List<Int>,
        popups: Map<String, List<String>> = emptyMap(),
        secondary: String? = null,
        isRtl: Boolean = false,
        composition: CompositionMode = CompositionMode.NONE,
    ): KeyboardLayout {
        val hasShift = script.hasCase || secondary != null
        val primaryRows = addShiftAndBackspace(buildPage(primary, rowWidths, popups), hasShift)
        val secondaryRows = secondary?.let { addShiftAndBackspace(buildPage(it, rowWidths, popups), true) }
        return KeyboardLayout(
            id = id,
            name = name,
            script = script,
            isRtl = isRtl,
            primaryRows = primaryRows,
            secondaryRows = secondaryRows,
            bottomRow = bottomRow,
            composition = composition,
        )
    }

    val latin = makeLayout(
        id = "latin",
        name = "Latin",
        script = Script.LATIN,
        primary = "qwertyuiopasdfghjklzxcvbnm",
        rowWidths = listOf(10, 9, 7),
        popups = latinPopups,
    )

    val cyrillic = makeLayout(
        id = "cyrillic",
        name = "Cyrillic",
        script = Script.CYRILLIC,
        primary = "йцукенгшщзхъфывапролджэячсмитьбю",
        rowWidths = listOf(12, 11, 9),
        popups = cyrillicPopups,
    )

    val arabic = makeLayout(
        id = "arabic",
        name = "Arabic / Persian",
        script = Script.ARABIC,
        primary = "ضصثقفغعهخحجشسیبلاتنمکگظطزژرذدپوچ",
        rowWidths = listOf(11, 11, 10),
        popups = arabicPopups,
        isRtl = true,
    )

    val hebrew = makeLayout(
        id = "hebrew",
        name = "Hebrew",
        script = Script.HEBREW,
        primary = "קראטוןםפשדגכעיחלךףזסבהנמצתץ",
        rowWidths = listOf(10, 10, 9),
        popups = hebrewPopups,
        isRtl = true,
    )

    val greek = makeLayout(
        id = "greek",
        name = "Greek",
        script = Script.GREEK,
        primary = "ςερτυθιοπασδφγηξκλζχψωβνμ",
        rowWidths = listOf(10, 10, 7),
        popups = greekPopups,
    )

    val armenian = makeLayout(
        id = "armenian",
        name = "Armenian",
        script = Script.ARMENIAN,
        primary = "քոեռտըցւփօասդֆգհյկլզխծվբնմշ",
        rowWidths = listOf(10, 9, 8),
        popups = armenianPopups,
    )

    val georgian = makeLayout(
        id = "georgian",
        name = "Georgian",
        script = Script.GEORGIAN,
        primary = "ქწერტყუიოპასდფგჰჯკლზხცვბნმ",
        rowWidths = listOf(10, 10, 7),
        popups = georgianPopups,
    )

    val ethiopic = makeLayout(
        id = "ethiopic",
        name = "Ethiopic",
        script = Script.ETHIOPIC,
        primary = "ሀለሐመሠረሰሸቀበተቸኀነኘአከኸወዐዘዠየደጀገጠጨጰጸፀፈ",
        rowWidths = listOf(10, 10, 10),
        popups = ethiopicPopups,
    )

    val devanagari = makeLayout(
        id = "devanagari",
        name = "Devanagari",
        script = Script.DEVANAGARI,
        primary = "ँंः़ािीुूृॄेैॉोौ्कखगघङचछजझञटठडढणतथदधनपफबभमयरलळवशषसहअआइईउऊऋऌएऐओऔऽॐ",
        rowWidths = listOf(12, 12, 12, 10),
    )

    val bengali = makeLayout(
        id = "bengali",
        name = "Bengali",
        script = Script.BENGALI,
        primary = "ঁংঃ়ািীুূৃৄেৈোৌ্কখগঘঙচছজঝঞটঠডঢণতথদধনপফবভমযরলশষসহঅআইঈউঊঋঌএঐওঔৎড়ঢ়য়ৰৱ",
        rowWidths = listOf(12, 12, 12, 10),
    )

    val gurmukhi = makeLayout(
        id = "gurmukhi",
        name = "Gurmukhi",
        script = Script.GURMUKHI,
        primary = "ਁਂਃ਼ਾਿੀੁੂੇੈੋੌ੍ੰੱਕਖਗਘਙਚਛਜਝਞਟਠਡਢਣਤਥਦਧਨਪਫਬਭਮਯਰਲਲ਼ਵਸ਼ਸਹਅਆਇਈਉਊਏਐਓਔਖ਼ਗ਼ਜ਼ੜਫ਼ੲੳ",
        rowWidths = listOf(12, 12, 12, 10),
    )

    val gujarati = makeLayout(
        id = "gujarati",
        name = "Gujarati",
        script = Script.GUJARATI,
        primary = "ઁંઃ઼ાિીુૂૃૄૅેૈૉોૌ્કખગઘઙચછજઝઞટઠડઢણતથદધનપફબભમયરલળવશષસહઅઆઇઈઉઊઋઌઍએઐઑઓઔ",
        rowWidths = listOf(12, 12, 12, 10),
    )

    val odia = makeLayout(
        id = "odia",
        name = "Odia",
        script = Script.ODIA,
        primary = "ଁଂଃ଼ାିୀୁୂୃୄେୈୋୌ୍କଖଗଘଙଚଛଜଝଞଟଠଡଢଣତଥଦଧନପଫବଭମଯରଲଳଵଶଷସହଅଆଇଈଉଊଋଌଏଐଓଔଡ଼ଢ଼ୟୱ",
        rowWidths = listOf(12, 12, 12, 10),
    )

    val tamil = makeLayout(
        id = "tamil",
        name = "Tamil",
        script = Script.TAMIL,
        primary = "ஂாிீுூெேைொோௌ்கஙசஜஞடணதநனபமயரறலளழவஶஷஸஹஅஆஇஈஉஊஎஏஐஒஓஔஃ",
        rowWidths = listOf(12, 12, 12, 10),
    )

    val telugu = makeLayout(
        id = "telugu",
        name = "Telugu",
        script = Script.TELUGU,
        primary = "ఁంః఼ాిీుూృౄెేైొోౌ్కఖగఘఙచఛజఝఞటఠడఢణతథదధనపఫబభమయరఱలళఴవశషసహఅఆఇఈఉఊఋఌఎఏఐఒఓఔ",
        rowWidths = listOf(12, 12, 12, 10),
    )

    val kannada = makeLayout(
        id = "kannada",
        name = "Kannada",
        script = Script.KANNADA,
        primary = "ಁಂಃ಼ಾಿೀುೂೃೄೆೇೈೊೋೌ್ಕಖಗಘಙಚಛಜಝಞಟಠಡಢಣತಥದಧನಪಫಬಭಮಯರಱಲಳವಶಷಸಹಅಆಇಈಉಊಋಌಎಏಐಒಓಔ",
        rowWidths = listOf(12, 12, 12, 10),
    )

    val malayalam = makeLayout(
        id = "malayalam",
        name = "Malayalam",
        script = Script.MALAYALAM,
        primary = "ഁംഃ഻഼ാിീുൂൃൄെേൈൊോൌ്ൗകഖഗഘങചഛജഝഞടഠഡഢണതഥദധനഩപഫബഭമയരറലളഴവശഷസഹഅആഇഈഉഊഋഌഎഏഐഒഓഔൺൻർൽൾൿ",
        rowWidths = listOf(12, 12, 12, 10),
    )

    val sinhala = makeLayout(
        id = "sinhala",
        name = "Sinhala",
        script = Script.SINHALA,
        primary = "ංඃ්ාැෑිීුූෘෙේෛොෝෞෟෲෳකඛගඝඞඟචඡජඣඤඥඦටඨඩඪණඬතථදධනඳපඵබභමඹයරලවශෂසහළෆඅආඇඈඉඊඋඌඍඎඏඐඑඒඓඔඕඖ",
        rowWidths = listOf(12, 12, 12, 10),
    )

    val thai = makeLayout(
        id = "thai",
        name = "Thai",
        script = Script.THAI,
        primary = "ัิีึืฺุู็่้๊๋์ํกขฃคฅฆงจฉชซฌญฎฏฐฑฒณดตถทธนบปผฝพฟภมยรฤลฦวศษสหฬอฮะาำเแโใไๅ",
        rowWidths = listOf(12, 12, 12, 10),
    )

    val lao = makeLayout(
        id = "lao",
        name = "Lao",
        script = Script.LAO,
        primary = "ັິີຶື຺ຸູົຼ່້໊໋໌ໍກຂຄງຈຊຍດຕຖທນບປຜຝພຟຠມຢຣລວສຫອຮະາຳຽເແໂໃໄ",
        rowWidths = listOf(12, 12, 12, 10),
    )

    val myanmar = makeLayout(
        id = "myanmar",
        name = "Myanmar",
        script = Script.MYANMAR,
        primary = "ါာိီုူေဲဳဴဵံ့း္်ျြွှကခဂဃငစဆဇဈဉညဋဌဍဎဏတထဒဓနပဖဗဘမယရလဝသဟဠအဢဣဤဥဦဧဨဩဪဿ",
        rowWidths = listOf(12, 12, 12, 10),
    )

    val khmer = makeLayout(
        id = "khmer",
        name = "Khmer",
        script = Script.KHMER,
        primary = "឴឵ាិីឹឺុូួើឿៀេែៃោៅំះៈ់កខគឃងចឆជឈញដឋឌឍណតថទធនបផពភមយរលវឝឞសហឡអឣឤឥឦឧឨឩឪឫឬឭឮឯឰឱឲឳ",
        rowWidths = listOf(12, 12, 12, 10),
    )

    val hangul = makeLayout(
        id = "hangul",
        name = "Korean (2-set)",
        script = Script.HANGUL,
        primary = "ㅂㅈㄷㄱㅅㅛㅕㅑㅐㅔㅁㄴㅇㄹㅎㅗㅓㅏㅣㅋㅌㅊㅍㅠㅜㅡ",
        rowWidths = listOf(10, 9, 7),
        popups = hangulPopups,
        composition = CompositionMode.HANGUL,
    )

    val japanese = makeLayout(
        id = "japanese",
        name = "Japanese (romaji)",
        script = Script.JAPANESE,
        primary = "qwertyuiopasdfghjklzxcvbnm",
        rowWidths = listOf(10, 9, 7),
        composition = CompositionMode.JAPANESE,
    )

    val chinese = makeLayout(
        id = "chinese",
        name = "Chinese (pinyin)",
        script = Script.CHINESE,
        primary = "qwertyuiopasdfghjklzxcvbnm",
        rowWidths = listOf(10, 9, 7),
        composition = CompositionMode.CHINESE,
    )

    val layouts: Map<String, KeyboardLayout> = listOf(
        latin, cyrillic, arabic, hebrew, greek, armenian, georgian, ethiopic,
        devanagari, bengali, gurmukhi, gujarati, odia, tamil, telugu, kannada,
        malayalam, sinhala, thai, lao, myanmar, khmer, hangul, japanese, chinese,
    ).associateBy { it.id }

    private fun lang(
        code: String,
        layoutId: String,
        isRtl: Boolean = false,
        dictionaryId: String? = null,
        composition: CompositionMode = CompositionMode.NONE,
    ): KeyboardLanguage = KeyboardLanguage(
        code = code,
        layoutId = layoutId,
        displayName = code,
        isRtl = isRtl,
        dictionaryId = dictionaryId,
        composition = composition,
    )

    private val latinLangs: List<Pair<String, String?>> = listOf(
        "en" to "en", "es" to "es", "it" to "it", "pt" to "pt",
        "uz-Latn" to "uz", "uz-Latin-Russian" to "uz",
        "id" to "id", "ms" to "ms", "fr" to "fr", "de" to "de",
        "tr" to "tr", "az" to "az", "pl" to "pl", "cs" to "cs", "sk" to "sk",
        "sr_latn" to "sh", "hr" to "sh", "bs" to "sh", "sl" to "sl",
        "vi" to "vi", "nl" to "nl", "sv" to "sv",
        "no-Bokmål" to "nb", "no-Nynorsk" to "nb", "da" to "da", "is" to "is",
        "af" to "af", "hu" to "hu", "fi" to "fi", "et" to "et",
        "ro" to "ro", "sq" to "sq", "lt" to "lt", "lv" to "lv",
        "ku-Kurmanji" to "ku", "tk" to "tk",
    )

    private val cyrillicLangs: List<Pair<String, String?>> = listOf(
        "ru" to "ru", "uk" to "uk", "bg" to "bg", "mk" to "mk",
        "sr" to "sr", "be" to "be", "uz-Cyrl" to "uz", "kk" to "kk",
        "ky" to "ky", "tt" to "tt", "ba" to "tt", "mn" to "mn", "tg" to "tg",
    )

    private val arabicLangs: List<Pair<String, String?>> = listOf(
        "fa" to "fa",
        "ar" to "ar", "ar-EG" to "ar", "ar-Levantine" to "ar", "ar-Gulf" to "ar",
        "ar-IQ" to "ar", "ar-MA" to "ar", "ar-DZ" to "ar", "ar-TN" to "ar",
        "ar-LY" to "ar", "ar-SD" to "ar", "ar-YE" to "ar", "ar-MR" to "ar",
        "ur" to "ur", "ku-Sorani" to "ckb",
    )

    private val indicLangs: List<Pair<String, String>> = listOf(
        "hi" to "devanagari", "hi-Deva" to "devanagari", "mr" to "devanagari", "mr-Deva" to "devanagari",
        "bn" to "bengali", "as" to "bengali", "pa" to "gurmukhi", "gu" to "gujarati",
        "or" to "odia", "ta" to "tamil", "te" to "telugu", "kn" to "kannada",
        "ml" to "malayalam", "si" to "sinhala",
    )

    val languages: Map<String, KeyboardLanguage> = buildMap {
        for ((code, dict) in latinLangs) put(code, lang(code, "latin", dictionaryId = dict))
        for ((code, dict) in cyrillicLangs) put(code, lang(code, "cyrillic", dictionaryId = dict))
        for ((code, dict) in arabicLangs) put(code, lang(code, "arabic", isRtl = true, dictionaryId = dict))
        put("he", lang("he", "hebrew", isRtl = true, dictionaryId = "he"))
        put("el", lang("el", "greek", dictionaryId = "el"))
        put("ka", lang("ka", "georgian", dictionaryId = "ka"))
        put("hy", lang("hy", "armenian", dictionaryId = "hy"))
        put("am", lang("am", "ethiopic", dictionaryId = "am"))
        put("km", lang("km", "khmer", dictionaryId = "km"))
        put("th", lang("th", "thai", dictionaryId = "th"))
        put("lo", lang("lo", "lao", dictionaryId = "lo"))
        put("my", lang("my", "myanmar", dictionaryId = "my"))
        for ((code, layoutId) in indicLangs) {
            val dict = when (code) {
                "hi", "hi-Deva" -> "hi"
                "mr", "mr-Deva" -> "mr"
                "bn" -> "bn"
                "as" -> "as"
                "pa" -> "pa"
                "gu" -> "gu"
                "or" -> "or"
                "ta" -> "ta"
                "te" -> "te"
                "kn" -> "kn"
                "ml" -> "ml"
                "si" -> "si"
                else -> null
            }
            put(code, lang(code, layoutId, dictionaryId = dict))
        }
        put("ko", lang("ko", "hangul", dictionaryId = "ko", composition = CompositionMode.HANGUL))
        for (code in listOf("ja", "ja-Hira", "ja-Kana")) {
            put(code, lang(code, "japanese", dictionaryId = "ja", composition = CompositionMode.JAPANESE))
        }
        for (code in listOf("zh-Hans", "zh-Hant", "yue")) {
            put(code, lang(code, "chinese", dictionaryId = "zh", composition = CompositionMode.CHINESE))
        }
    }

    /** Resolves a catalog language code to its keyboard language, falling back to English QWERTY. */
    fun languageFor(code: String?): KeyboardLanguage =
        languages[code] ?: languages.getValue("en")

    fun layoutFor(code: String?): KeyboardLayout =
        layouts.getValue(languageFor(code).layoutId)
}
