package com.funbuddy.app.data

import androidx.annotation.DrawableRes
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

/** A starter meme is a picture, a caption and a color; it is drawn on screen at any size. */
class Meme(
    override val id: String, @DrawableRes val art: Int, val caption: String, val color: Long, val tall: Boolean = false,
) : Item

class MyGif(override val id: String, override val file: File, override val words: String?, override val shape: Float) : Creation {
    override val type get() = GIF_TYPE
}

/** A starter GIF: one character that moves on a flat color. It becomes a file only when it is shared or saved. */
class Gif(override val id: String, @DrawableRes val art: Int, @StringRes val label: Int, val color: Long, val motion: Motion) : Item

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

val StarterMemes = listOf(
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

val StarterGifs = listOf(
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

private const val BIG_HEART = 5

enum class Badge(@StringRes val label: Int, @StringRes val how: Int, val color: Long, private val done: (Made, Int) -> Int, private val needed: Int = 1) {
    BigHeart(R.string.badge_heart, R.string.badge_heart_how, 0xFFFF4D7E, { _, favorites -> favorites }, BIG_HEART),
    Sticker(R.string.badge_sticker, R.string.badge_sticker_how, 0xFFFFB414, { made, _ -> made.stickers }),
    Meme(R.string.badge_meme, R.string.badge_meme_how, 0xFF35B2F2, { made, _ -> made.memes }),
    Gif(R.string.badge_gif, R.string.badge_gif_how, 0xFF8E6BE8, { made, _ -> made.gifs });

    /** How much of the way is done, 0 to 1. */
    fun progress(made: Made, favorites: Int) = (done(made, favorites).toFloat() / needed).coerceAtMost(1f)

    fun earned(made: Made, favorites: Int) = progress(made, favorites) >= 1f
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
