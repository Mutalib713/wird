package com.mosman.wird.audio

import com.mosman.wird.domain.SurahIndex

/**
 * What each sūrah weighs, for each voice, so a download can say its size before it starts.
 *
 * **Measured, not guessed.** Read on 2026-12-24 from the file lists inside everyayah.com's own zip of
 * each voice at 64 kbps (6,236 verses each), then added up per sūrah. A voice's "better" copy is that
 * size times [Voice.better]: from everyayah's 128 kbps lists for Alafasy and al-Husary, and from 60
 * verses sampled on Quran.com for al-Shatri and Abdul Basit. So the better sizes are close, not exact.
 */
object RecitationSizes {

    private class Voice(val better: Double, val lightKb: IntArray)

    /** Bytes in all of [surah]. An unknown voice is al-Shatri, as in [AudioQuality.urlFor]. */
    fun surah(reciter: String, quality: AudioQuality, surah: Int): Long {
        val voice = voices[reciter] ?: voices.getValue(DEFAULT)
        val light = voice.lightKb[surah - 1] * 1024L
        return if (quality == AudioQuality.LIGHT) light else (light * voice.better).toLong()
    }

    /** An average verse of [surah]. Verses differ a lot, so only add these up, never quote one. */
    fun verse(reciter: String, quality: AudioQuality, surah: Int): Long =
        surah(reciter, quality, surah) / (SurahIndex.byNumber(surah)?.verses ?: 1)

    fun wholeQuran(reciter: String, quality: AudioQuality): Long =
        (1..114).sumOf { surah(reciter, quality, it) }

    private const val DEFAULT = "Abu Bakr al-Shatri"

    private val voices = mapOf(
        DEFAULT to Voice(
            1.75,
            intArrayOf(
                421, 55509, 32762, 34329, 26242, 27375, 31818, 11796, 23980, 17756, 19076, 17874, 7657,
                8190, 7189, 16594, 13565, 14321, 8703, 12499, 11363, 12529, 10056, 12682, 8951, 12624,
                11093, 14446, 9441, 7435, 4622, 3348, 12175, 7925, 6893, 6645, 10795, 7015, 10604,
                11745, 7633, 7703, 8207, 3856, 4564, 6085, 4840, 5040, 3302, 4482, 3012, 2785, 2957,
                3032, 3918, 3713, 4879, 4604, 4070, 3275, 2042, 1466, 1647, 2059, 2916, 2452, 3007,
                2777, 2723, 2086, 2015, 2318, 1724, 2138, 1382, 2085, 1705, 2116, 1903, 1454, 958, 784,
                1654, 1039, 991, 525, 583, 821, 1305, 662, 494, 664, 366, 223, 325, 591, 263, 770, 329,
                377, 368, 257, 113, 264, 199, 158, 212, 93, 222, 148, 187, 91, 160, 192,
            ),
        ),
        "Mishary Rashid Alafasy" to Voice(
            1.99,
            intArrayOf(
                370, 57042, 37639, 37439, 29475, 34056, 37654, 14304, 28449, 21119, 21773, 19769, 9519,
                9557, 7557, 19897, 15641, 15706, 10041, 12848, 12374, 13879, 11733, 15364, 9273, 15596,
                13157, 15972, 10674, 9124, 5132, 3753, 12540, 8175, 7589, 8338, 11611, 8363, 12794,
                12325, 9026, 9151, 9667, 4538, 5021, 7466, 5759, 5630, 3892, 4412, 4361, 3883, 3710,
                3875, 5475, 5802, 6445, 4749, 4887, 3502, 2254, 1639, 1979, 2512, 2797, 2771, 3501,
                3583, 3187, 2499, 2196, 2611, 1888, 2572, 1665, 2466, 2263, 2150, 1902, 1625, 1016, 891,
                2283, 1161, 1431, 705, 767, 976, 1556, 851, 586, 801, 441, 275, 471, 673, 285, 893, 398,
                481, 427, 421, 160, 382, 313, 262, 383, 124, 354, 200, 253, 108, 191, 326,
            ),
        ),
        "Mahmoud Khalil Al-Husary" to Voice(
            2.01,
            intArrayOf(
                378, 93591, 53931, 53994, 43451, 49777, 50696, 19512, 40563, 27826, 25769, 26768, 12663,
                12912, 10580, 27352, 23616, 22376, 11613, 18011, 17437, 19755, 16629, 20897, 13719,
                23658, 20001, 24533, 15934, 13455, 8768, 6408, 18985, 11504, 11096, 11171, 16170, 11847,
                18118, 18311, 11605, 13361, 14632, 6515, 8301, 8977, 8455, 7945, 5985, 6099, 5350, 4712,
                5323, 5689, 8026, 7770, 8603, 7725, 6491, 4662, 3213, 2515, 2970, 3888, 4175, 4456,
                5184, 5269, 3695, 3362, 3218, 3960, 2922, 3426, 2331, 4033, 3447, 3094, 3086, 2161,
                1637, 1345, 3121, 1752, 1799, 996, 1186, 1653, 2472, 1360, 920, 1225, 653, 407, 577,
                1140, 439, 1371, 606, 653, 622, 501, 233, 534, 367, 317, 446, 179, 427, 301, 341, 198,
                288, 364,
            ),
        ),
        "Abdul Basit Abdul Samad" to Voice(
            2.98,
            intArrayOf(
                332, 76975, 41281, 42256, 32155, 38339, 44686, 13019, 26232, 18641, 19089, 17288, 8332,
                7933, 6569, 19302, 17722, 18270, 11043, 14998, 14541, 14629, 12069, 12950, 8305, 14627,
                14782, 17607, 11640, 9172, 4807, 3500, 12480, 8033, 7594, 6845, 9030, 7775, 13430,
                14315, 9423, 10128, 10408, 4457, 5868, 7918, 6595, 6285, 3922, 3868, 4181, 3618, 4004,
                4237, 4855, 4894, 6262, 5243, 5383, 4524, 2446, 1942, 2116, 2737, 3335, 3328, 3804,
                3655, 3283, 2742, 2764, 3227, 2304, 3190, 1970, 2857, 2244, 2152, 2030, 1669, 1150, 905,
                1981, 1145, 1118, 700, 802, 1004, 1494, 869, 641, 865, 474, 276, 363, 771, 288, 937,
                398, 427, 409, 327, 148, 366, 234, 205, 277, 113, 288, 184, 227, 110, 195, 238,
            ),
        ),
    )
}
