package com.funbuddy.app.data

import androidx.annotation.DrawableRes
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import com.funbuddy.app.R
import com.funbuddy.app.maker.Motion
import java.io.File

/** Anything the pages can list. [id] is saved in favorites, so it must never change. */
sealed interface Item {
    val id: String
}

/** Starter packs have a [label]; packs the user made have a [name], and only those can be renamed or deleted. */
data class Pack(val id: String, val color: Long, @StringRes val label: Int = 0, val name: String? = null)

private val Buddy = Pack("buddy", 0xFF7A35F0, R.string.pack_buddy)
private val Pets = Pack("pets", 0xFFF0489B, R.string.pack_pets)
private val Words = Pack("words", 0xFF0A8CFF, R.string.pack_words)
private val Love = Pack("love", 0xFFD6293E, R.string.pack_love)
private val Money = Pack("money", 0xFF2B8A3E, R.string.pack_money)
private val BhaiCat = Pack("bhai", 0xFF0C7C8C, R.string.pack_bhai)
private val BuddyBoy = Pack("boy", 0xFFC2500A, R.string.pack_boy)
val StarterPacks = listOf(Buddy, Love, Money, BhaiCat, BuddyBoy, Pets, Words)

/** Colors new packs take in turn. White text stays readable on all of them. */
private val PackColors = listOf(0xFF0B8F3A, 0xFFD9480F, 0xFF0C7C8C, 0xFFC2255C, 0xFF5E4BC9)

fun packColor(madeSoFar: Int) = PackColors[madeSoFar % PackColors.size]

sealed interface Sticker : Item {
    val packId: String
}

class StarterSticker(override val id: String, @DrawableRes val art: Int, @StringRes val label: Int, pack: Pack) : Sticker {
    override val packId = pack.id
}

/** A sticker the user made. [file] never changes once written. [words] is the text on it, if any. */
class MySticker(override val id: String, override val packId: String, val file: File, val words: String?) : Sticker

/** A finished picture the user made. [file] never changes once written. [shape] is its height for a width of 1. */
sealed interface Creation : Item {
    val file: File
    val words: String?
    val shape: Float
    val type: String
}

class MyMeme(override val id: String, override val file: File, override val words: String?, override val shape: Float) : Creation {
    override val type get() = MEME_TYPE
}

/**
 * A starter meme with a [caption]. Either [art] is one character, drawn on a [color] with the caption below it, or it is a
 * whole square scene and [words] is a clear picture of the same size with the caption, laid over it.
 */
class Meme(
    override val id: String, @DrawableRes val art: Int, val caption: String, val color: Long = 0, val tall: Boolean = false,
    @DrawableRes val words: Int = 0,
) : Item {
    val scene get() = words != 0
}

class MyGif(override val id: String, override val file: File, override val words: String?, override val shape: Float) : Creation {
    override val type get() = GIF_TYPE
}

/**
 * A starter GIF. It becomes a file only when it is shared or saved. Either one character that moves on a flat color,
 * or one with [words]: then [art] holds a background and several poses that show in turn, see `PoseGif.kt`.
 */
class Gif(
    override val id: String, @DrawableRes val art: Int, @StringRes val label: Int, val color: Long, val motion: Motion,
    @DrawableRes val words: Int = 0, val dance: Boolean = false,
) : Item {
    val posed get() = words != 0
}

val StarterStickers = listOf(
    StarterSticker("sticker_jump", R.drawable.sticker_jump, R.string.art_jump, Buddy),
    StarterSticker("sticker_laugh", R.drawable.sticker_laugh, R.string.art_laugh, Buddy),
    StarterSticker("sticker_cry", R.drawable.sticker_cry, R.string.art_cry, Buddy),
    StarterSticker("sticker_thumbs_up", R.drawable.sticker_thumbs_up, R.string.art_thumbs_up, Buddy),
    StarterSticker("sticker_love", R.drawable.sticker_love, R.string.art_love, Buddy),
    StarterSticker("sticker_sleep", R.drawable.sticker_sleep, R.string.art_sleep, Buddy),
    StarterSticker("sticker_kitten", R.drawable.sticker_cool_kitten, R.string.art_kitten, Pets),
    StarterSticker("sticker_puppy", R.drawable.sticker_happy_puppy, R.string.art_puppy, Pets),
    StarterSticker("sticker_lol", R.drawable.sticker_lol, R.string.art_lol, Words),
    StarterSticker("sticker_good_vibes", R.drawable.sticker_good_vibes, R.string.art_good_vibes, Words),
    StarterSticker("sticker_love_fire", R.drawable.sticker_love_fire, R.string.sticker_love_fire, Love),
    StarterSticker("sticker_love_hmm", R.drawable.sticker_love_hmm, R.string.sticker_love_hmm, Love),
    StarterSticker("sticker_love_look", R.drawable.sticker_love_look, R.string.sticker_love_look, Love),
    StarterSticker("sticker_love_shy", R.drawable.sticker_love_shy, R.string.sticker_love_shy, Love),
    StarterSticker("sticker_love_want_you", R.drawable.sticker_love_want_you, R.string.sticker_love_want_you, Love),
    StarterSticker("sticker_love_love_you", R.drawable.sticker_love_love_you, R.string.sticker_love_love_you, Love),
    StarterSticker("sticker_love_crush", R.drawable.sticker_love_crush, R.string.sticker_love_crush, Love),
    StarterSticker("sticker_love_come", R.drawable.sticker_love_come, R.string.sticker_love_come, Love),
    StarterSticker("sticker_love_hug", R.drawable.sticker_love_hug, R.string.sticker_love_hug, Love),
    StarterSticker("sticker_love_secret", R.drawable.sticker_love_secret, R.string.sticker_love_secret, Love),
    StarterSticker("sticker_love_seen", R.drawable.sticker_love_seen, R.string.sticker_love_seen, Love),
    StarterSticker("sticker_love_what", R.drawable.sticker_love_what, R.string.sticker_love_what, Love),
    StarterSticker("sticker_love_with_you", R.drawable.sticker_love_with_you, R.string.sticker_love_with_you, Love),
    StarterSticker("sticker_love_kiss", R.drawable.sticker_love_kiss, R.string.sticker_love_kiss, Love),
    StarterSticker("sticker_love_okay_boss", R.drawable.sticker_love_okay_boss, R.string.sticker_love_okay_boss, Love),
    StarterSticker("sticker_money_no_money", R.drawable.sticker_money_no_money, R.string.sticker_money_no_money, Money),
    StarterSticker("sticker_money_no_worry", R.drawable.sticker_money_no_worry, R.string.sticker_money_no_worry, Money),
    StarterSticker("sticker_money_budget", R.drawable.sticker_money_budget, R.string.sticker_money_budget, Money),
    StarterSticker("sticker_money_savings_gone", R.drawable.sticker_money_savings_gone, R.string.sticker_money_savings_gone, Money),
    StarterSticker("sticker_money_empty_wallet", R.drawable.sticker_money_empty_wallet, R.string.sticker_money_empty_wallet, Money),
    StarterSticker("sticker_money_salary", R.drawable.sticker_money_salary, R.string.sticker_money_salary, Money),
    StarterSticker("sticker_money_emi", R.drawable.sticker_money_emi, R.string.sticker_money_emi, Money),
    StarterSticker("sticker_money_crisis", R.drawable.sticker_money_crisis, R.string.sticker_money_crisis, Money),
    StarterSticker("sticker_money_bills", R.drawable.sticker_money_bills, R.string.sticker_money_bills, Money),
    StarterSticker("sticker_money_coming", R.drawable.sticker_money_coming, R.string.sticker_money_coming, Money),
    StarterSticker("sticker_money_what_to_do", R.drawable.sticker_money_what_to_do, R.string.sticker_money_what_to_do, Money),
    StarterSticker("sticker_money_savings", R.drawable.sticker_money_savings, R.string.sticker_money_savings, Money),
    StarterSticker("sticker_money_deadline", R.drawable.sticker_money_deadline, R.string.sticker_money_deadline, Money),
    StarterSticker("sticker_money_budget_down", R.drawable.sticker_money_budget_down, R.string.sticker_money_budget_down, Money),
    StarterSticker("sticker_money_save_me", R.drawable.sticker_money_save_me, R.string.sticker_money_save_me, Money),
    StarterSticker("sticker_bhai_boss", R.drawable.sticker_bhai_boss, R.string.sticker_bhai_boss, BhaiCat),
    StarterSticker("sticker_bhai_haha", R.drawable.sticker_bhai_haha, R.string.sticker_bhai_haha, BhaiCat),
    StarterSticker("sticker_bhai_trouble", R.drawable.sticker_bhai_trouble, R.string.sticker_bhai_trouble, BhaiCat),
    StarterSticker("sticker_bhai_sleep", R.drawable.sticker_bhai_sleep, R.string.sticker_bhai_sleep, BhaiCat),
    StarterSticker("sticker_bhai_oh_no", R.drawable.sticker_bhai_oh_no, R.string.sticker_bhai_oh_no, BhaiCat),
    StarterSticker("sticker_bhai_love", R.drawable.sticker_bhai_love, R.string.sticker_bhai_love, BhaiCat),
    StarterSticker("sticker_bhai_deal", R.drawable.sticker_bhai_deal, R.string.sticker_bhai_deal, BhaiCat),
    StarterSticker("sticker_bhai_chill", R.drawable.sticker_bhai_chill, R.string.sticker_bhai_chill, BhaiCat),
    StarterSticker("sticker_bhai_tea", R.drawable.sticker_bhai_tea, R.string.sticker_bhai_tea, BhaiCat),
    StarterSticker("sticker_bhai_ride", R.drawable.sticker_bhai_ride, R.string.sticker_bhai_ride, BhaiCat),
    StarterSticker("sticker_bhai_peek", R.drawable.sticker_bhai_peek, R.string.sticker_bhai_peek, BhaiCat),
    StarterSticker("sticker_bhai_cry", R.drawable.sticker_bhai_cry, R.string.sticker_bhai_cry, BhaiCat),
    StarterSticker("sticker_bhai_legend", R.drawable.sticker_bhai_legend, R.string.sticker_bhai_legend, BhaiCat),
    StarterSticker("sticker_bhai_food", R.drawable.sticker_bhai_food, R.string.sticker_bhai_food, BhaiCat),
    StarterSticker("sticker_bhai_dab", R.drawable.sticker_bhai_dab, R.string.sticker_bhai_dab, BhaiCat),
    StarterSticker("sticker_boy_haha", R.drawable.sticker_boy_haha, R.string.sticker_boy_haha, BuddyBoy),
    StarterSticker("sticker_boy_great", R.drawable.sticker_boy_great, R.string.sticker_boy_great, BuddyBoy),
    StarterSticker("sticker_boy_love", R.drawable.sticker_boy_love, R.string.sticker_boy_love, BuddyBoy),
    StarterSticker("sticker_boy_please", R.drawable.sticker_boy_please, R.string.sticker_boy_please, BuddyBoy),
    StarterSticker("sticker_boy_what", R.drawable.sticker_boy_what, R.string.sticker_boy_what, BuddyBoy),
    StarterSticker("sticker_boy_crazy", R.drawable.sticker_boy_crazy, R.string.sticker_boy_crazy, BuddyBoy),
    StarterSticker("sticker_boy_angry", R.drawable.sticker_boy_angry, R.string.sticker_boy_angry, BuddyBoy),
    StarterSticker("sticker_boy_alas", R.drawable.sticker_boy_alas, R.string.sticker_boy_alas, BuddyBoy),
    StarterSticker("sticker_boy_good_night", R.drawable.sticker_boy_good_night, R.string.sticker_boy_good_night, BuddyBoy),
    StarterSticker("sticker_boy_tea", R.drawable.sticker_boy_tea, R.string.sticker_boy_tea, BuddyBoy),
    StarterSticker("sticker_boy_deal", R.drawable.sticker_boy_deal, R.string.sticker_boy_deal, BuddyBoy),
    StarterSticker("sticker_boy_yes", R.drawable.sticker_boy_yes, R.string.sticker_boy_yes, BuddyBoy),
    StarterSticker("sticker_boy_love_you", R.drawable.sticker_boy_love_you, R.string.sticker_boy_love_you, BuddyBoy),
    StarterSticker("sticker_boy_work", R.drawable.sticker_boy_work, R.string.sticker_boy_work, BuddyBoy),
    StarterSticker("sticker_boy_what_now", R.drawable.sticker_boy_what_now, R.string.sticker_boy_what_now, BuddyBoy),
    StarterSticker("sticker_boy_yahoo", R.drawable.sticker_boy_yahoo, R.string.sticker_boy_yahoo, BuddyBoy),
)

/** Art the Sticker Maker can add. Saved projects hold these ids, so they must never change. */
val StarterArt: Map<String, Int> =
    StarterStickers.associate { it.id to it.art } + mapOf("art_star" to R.drawable.art_star, "art_flower" to R.drawable.art_flower)

private fun scene(id: String, @DrawableRes art: Int, @DrawableRes words: Int, caption: String) = Meme(id, art, caption, words = words)

val StarterMemes = listOf(
    scene("meme_no_stress", R.drawable.meme_no_stress, R.drawable.meme_no_stress_words, "প্যারা নাই, চিল!"),
    scene("meme_jackfruit", R.drawable.meme_jackfruit, R.drawable.meme_jackfruit_words, "এত বড়! ধরবো কীভাবে?"),
    scene("meme_less_attitude", R.drawable.meme_less_attitude, R.drawable.meme_less_attitude_words, "ভাব কম নে!"),
    scene("meme_charger", R.drawable.meme_charger, R.drawable.meme_charger_words, "আস্তে ঢোকাও, ভেঙে যাবে!"),
    scene("meme_mind_blown", R.drawable.meme_mind_blown, R.drawable.meme_mind_blown_words, "মাথা নষ্ট মামা!"),
    scene("meme_more_chili", R.drawable.meme_more_chili, R.drawable.meme_more_chili_words, "ঝাল বেশি দেন মামা!"),
    scene("meme_motorbike", R.drawable.meme_motorbike, R.drawable.meme_motorbike_words, "একবারে হয় না, আবার করো!"),
    scene("meme_work_tomorrow", R.drawable.meme_work_tomorrow, R.drawable.meme_work_tomorrow_words, "কাজ কাল করবো!"),
    scene("meme_umbrella", R.drawable.meme_umbrella, R.drawable.meme_umbrella_words, "কাছে আসো, ভিজে যাবা!"),
    scene("meme_bus", R.drawable.meme_bus, R.drawable.meme_bus_words, "আরেকটু ভিতরে যান ভাই!"),
    scene("meme_gossip", R.drawable.meme_gossip, R.drawable.meme_gossip_words, "মামা, কাহিনি কী?"),
    scene("meme_needle", R.drawable.meme_needle, R.drawable.meme_needle_words, "ফুটো পাচ্ছি না!"),
    scene("meme_no_food", R.drawable.meme_no_food, R.drawable.meme_no_food_words, "খাবার কই?"),
    scene("meme_tyre", R.drawable.meme_tyre, R.drawable.meme_tyre_words, "জোরে চাপ দাও, শক্ত হচ্ছে না!"),
    scene("meme_pointless", R.drawable.meme_pointless, R.drawable.meme_pointless_words, "হুদাই!"),
    scene("meme_power_cut", R.drawable.meme_power_cut, R.drawable.meme_power_cut_words, "কারেন্ট গেছে, এবার কী করি?"),
    scene("meme_empty_wallet", R.drawable.meme_empty_wallet, R.drawable.meme_empty_wallet_words, "বেতন শেষ, মাস বাকি!"),
    scene("meme_banana", R.drawable.meme_banana, R.drawable.meme_banana_words, "কলা ছোট, কিন্তু মিষ্টি!"),
    scene("meme_stuck", R.drawable.meme_stuck, R.drawable.meme_stuck_words, "চিপায় পড়ছি!"),
    scene("meme_hot_tea", R.drawable.meme_hot_tea, R.drawable.meme_hot_tea_words, "গরম গরম না হলে মজা নাই!"),
    Meme("meme_monday", R.drawable.sticker_sleep, "MONDAY MOOD", 0xFF8FB8FF),
    Meme("meme_cool", R.drawable.sticker_cool_kitten, "TOO COOL", 0xFFFFC928, tall = true),
    Meme("meme_weekend", R.drawable.sticker_happy_puppy, "WEEKEND!", 0xFF7BD389, tall = true),
    Meme("meme_no_wifi", R.drawable.sticker_cry, "NO WIFI", 0xFFB9A3F5),
    Meme("meme_salary", R.drawable.sticker_jump, "বেতন পেয়েছি!", 0xFF52CFE0),
    Meme("meme_joke", R.drawable.sticker_laugh, "MY OWN JOKE", 0xFFFF9EC4, tall = true),
    Meme("meme_food", R.drawable.sticker_love, "খাবার এসেছে!", 0xFFFFB27A, tall = true),
    Meme("meme_boss", R.drawable.sticker_thumbs_up, "SURE, BOSS", 0xFF9BDB6B),
    Meme("meme_grass", R.drawable.art_flower, "TOUCH GRASS", 0xFF6FC3FF),
    Meme("meme_main", R.drawable.art_star, "MAIN CHARACTER", 0xFF8E6BE8, tall = true),
)

private fun poses(id: String, @DrawableRes art: Int, @DrawableRes words: Int, @StringRes label: Int, color: Long, dance: Boolean = false) =
    Gif(id, art, label, color, Motion.Bounce, words, dance)

val StarterGifs = listOf(
    poses("gif_free_tonight", R.drawable.gif_free_tonight, R.drawable.gif_free_tonight_words, R.string.gif_free_tonight, 0xFF4A2A9C),
    poses("gif_naughty", R.drawable.gif_naughty, R.drawable.gif_naughty_words, R.string.gif_naughty, 0xFFFFA8CD),
    poses("gif_heat", R.drawable.gif_heat, R.drawable.gif_heat_words, R.string.gif_heat, 0xFFFFAF62),
    poses("gif_body", R.drawable.gif_body, R.drawable.gif_body_words, R.string.gif_body, 0xFFFF8E5C),
    poses("gif_caught", R.drawable.gif_caught, R.drawable.gif_caught_words, R.string.gif_caught, 0xFF4C469F),
    poses("gif_dead_laughing", R.drawable.gif_dead_laughing, R.drawable.gif_dead_laughing_words, R.string.gif_dead_laughing, 0xFF8CD8FF),
    poses("gif_dance", R.drawable.gif_dance, R.drawable.gif_dance_words, R.string.gif_dance, 0xFFC662DC, dance = true),
    poses("gif_lazy", R.drawable.gif_lazy, R.drawable.gif_lazy_words, R.string.gif_lazy, 0xFF9CE2C0),
    poses("gif_five_minutes", R.drawable.gif_five_minutes, R.drawable.gif_five_minutes_words, R.string.gif_five_minutes, 0xFFC1E7FF),
    poses("gif_sleepless", R.drawable.gif_sleepless, R.drawable.gif_sleepless_words, R.string.gif_sleepless, 0xFF3D3A87),
    Gif("gif_jump", R.drawable.sticker_jump, R.string.art_jump, 0xFF35B2F2, Motion.Bounce),
    Gif("gif_laugh", R.drawable.sticker_laugh, R.string.art_laugh, 0xFFF76CAE, Motion.Wiggle),
    Gif("gif_kitten", R.drawable.sticker_cool_kitten, R.string.art_kitten, 0xFF45C878, Motion.Sway),
    Gif("gif_thumbs_up", R.drawable.sticker_thumbs_up, R.string.art_thumbs_up, 0xFFFFA63D, Motion.Pulse),
    Gif("gif_love", R.drawable.sticker_love, R.string.art_love, 0xFFFF8FA3, Motion.Pulse),
    Gif("gif_puppy", R.drawable.sticker_happy_puppy, R.string.art_puppy, 0xFF8E6BE8, Motion.Wiggle),
    Gif("gif_sleep", R.drawable.sticker_sleep, R.string.art_sleep, 0xFF7C93E8, Motion.Sway),
    Gif("gif_cry", R.drawable.sticker_cry, R.string.art_cry, 0xFFFFC928, Motion.Wiggle),
    Gif("gif_flower", R.drawable.art_flower, R.string.art_flower, 0xFF52CFE0, Motion.Sway),
    Gif("gif_star", R.drawable.art_star, R.string.art_star, 0xFF5E4BC9, Motion.Bounce),
)

enum class Filter(@StringRes val label: Int) { All(R.string.filter_all), Mine(R.string.filter_mine), Favorites(R.string.filter_favorites) }

fun <T : Item> visible(starters: List<T>, mine: List<T>, filter: Filter, favorites: Set<String>): List<T> = when (filter) {
    Filter.All -> mine + starters
    Filter.Mine -> mine
    Filter.Favorites -> (mine + starters).filter { it.id in favorites }
}

/** How many things the user has made. Starter content never counts. */
data class Made(val stickers: Int = 0, val memes: Int = 0, val gifs: Int = 0)

/** [toGo] says how many are left, for badges that need more than one. */
enum class Badge(
    @StringRes val label: Int, @StringRes val how: Int, @DrawableRes val art: Int, private val done: (Made, Int) -> Int,
    val needed: Int = 1, @PluralsRes val toGo: Int? = null,
) {
    Sticker(R.string.badge_sticker, R.string.badge_sticker_how, R.drawable.badge_sticker, { made, _ -> made.stickers }),
    Meme(R.string.badge_meme, R.string.badge_meme_how, R.drawable.badge_meme, { made, _ -> made.memes }),
    Gif(R.string.badge_gif, R.string.badge_gif_how, R.drawable.badge_gif, { made, _ -> made.gifs }),
    BigHeart(R.string.badge_heart, R.string.badge_heart_how, R.drawable.badge_heart, { _, favorites -> favorites }, 5, R.plurals.favorites_to_go),
    StickerKing(R.string.badge_king, R.string.badge_king_how, R.drawable.badge_crown, { made, _ -> made.stickers }, 10, R.plurals.stickers_to_go),
    Legend(
        R.string.badge_legend, R.string.badge_legend_how, R.drawable.badge_trophy,
        { made, _ -> made.stickers + made.memes + made.gifs }, 25, R.plurals.creations_to_go,
    );

    /** How many of the [needed] things are done. */
    fun count(made: Made, favorites: Int) = done(made, favorites).coerceAtMost(needed)

    fun earned(made: Made, favorites: Int) = count(made, favorites) >= needed
}

/** The badges as they stand along the road: earned ones first, then the ones to win. */
fun badgeRoad(made: Made, favorites: Int): List<Badge> = Badge.entries.sortedByDescending { it.earned(made, favorites) }

/** The pictures a user can pick for the profile. Saved by name, so never rename one. */
enum class BuddyLook(@DrawableRes val art: Int, @StringRes val label: Int) {
    Waves(R.drawable.buddy_waves, R.string.art_waves),
    Laughs(R.drawable.sticker_laugh, R.string.art_laugh),
    Loves(R.drawable.sticker_love, R.string.art_love),
    ThumbsUp(R.drawable.sticker_thumbs_up, R.string.art_thumbs_up),
    Sleeps(R.drawable.sticker_sleep, R.string.art_sleep),
    Cries(R.drawable.sticker_cry, R.string.art_cry),
    Kitten(R.drawable.sticker_cool_kitten, R.string.art_kitten),
    Puppy(R.drawable.sticker_happy_puppy, R.string.art_puppy),
}

/** What the user finished last, newest first, at most [most]. Reads file times, so call it off the main thread. */
fun latest(stickers: List<MySticker>, creations: List<Creation>, most: Int): List<Item> =
    (stickers.map { it to it.file } + creations.map { it to it.file })
        .map { (item, file) -> item to file.lastModified() }
        .sortedByDescending { it.second }.take(most).map { it.first }

const val NAME_MAX = 20

/** The name as it will be saved, or null when nothing readable is left. */
fun cleanName(input: String): String? =
    input.replace(Regex("\\s+"), " ").trim().take(NAME_MAX).trim().ifEmpty { null }

private const val RECENT_MAX = 24

/** [recent] with [id] moved or added to the front. */
fun withNewest(recent: List<String>, id: String) = (listOf(id) + (recent - id)).take(RECENT_MAX)
