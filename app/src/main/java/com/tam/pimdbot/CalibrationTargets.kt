package com.tam.pimdbot

/**
 * Every screen spot the bot may need to tap.
 *
 * Positions are stored as fractions of the screen (0.0–1.0), so they survive
 * resolution changes. A few targets already have a default position measured
 * from the user's own Galaxy A12 (720x1560) screenshots — the user should
 * still check them in the game and re-record any that are off.
 *
 * SAFETY BY DESIGN — there is deliberately NO target for:
 *  - Jobs (bottom nav) — the bot must never do Jobs
 *  - "SPIN FOR 100" — the bot collects tokens only, it never spins
 *  - "SPEED UP" — the bot never spends premium currency to speed a Timer Box
 *  - Hiring / dorm mates — the bot never hires anyone (no "upgrade glitch")
 * If a button has no target here, the bot physically cannot tap it.
 */
enum class CalTarget(
    val key: String,
    val label: String,
    val defaultFraction: Pair<Float, Float>? = null
) {
    PARTY_BUTTON(
        "party_button",
        "Party button (red square on home)"
    ),
    ATTACK_BUTTON(
        "attack_button",
        "Attack button (party screen)",
        Pair(0.32f, 0.875f)
    ),
    REPEAT_ACTION(
        "repeat_action",
        "Repeat Action button (party screen — main hit button)",
        Pair(0.75f, 0.875f)
    ),
    ACTION_CELL_1(
        "action_cell_1",
        "Action cell 1 — top-left of picker (e.g. STREAM)"
    ),
    ACTION_CELL_2(
        "action_cell_2",
        "Action cell 2 — top-right of picker (e.g. FEED)"
    ),
    ACTION_CELL_3(
        "action_cell_3",
        "Action cell 3 — bottom-left of picker (e.g. DRESS UP)"
    ),
    ACTION_CELL_4(
        "action_cell_4",
        "Action cell 4 — bottom-right of picker (e.g. ITEM)"
    ),
    SPIN_ICON(
        "spin_icon",
        "SPIN wheel icon (home, right edge)",
        Pair(0.93f, 0.55f)
    ),
    FREE_TOKENS(
        "free_tokens",
        "FREE TOKENS button (spinner screen)",
        Pair(0.33f, 0.89f)
    ),
    TIMER_ICON(
        "timer_icon",
        "Timer coconut icon (home, right edge)",
        Pair(0.93f, 0.72f)
    ),
    TIMER_BOXES_TAB(
        "timer_boxes_tab",
        "TIMER BOXES tab (Time Tracker popup)"
    ),
    OWNED_BOX_SLOT(
        "owned_box_slot",
        "Owned box slot (tap to start unlocking)"
    ),
    UNLOCKING_BOX(
        "unlocking_box",
        "Currently unlocking box (tap to open when done)"
    ),
    PHONE_ICON(
        "phone_icon",
        "Phone / Stories icon (home, bottom-left)",
        Pair(0.07f, 0.72f)
    ),
    LITE_BOX_CARD(
        "lite_box_card",
        "LITE Box card (Stories screen)"
    ),
    CLAIM_BUTTON(
        "claim_button",
        "Claim / Collect / Open button"
    );

    companion object {
        /** Targets the bot cannot run at all without. */
        val REQUIRED = listOf(PARTY_BUTTON, ATTACK_BUTTON, REPEAT_ACTION)

        /** The four cells of the 2x2 action picker. */
        val ACTION_CELLS = listOf(ACTION_CELL_1, ACTION_CELL_2, ACTION_CELL_3, ACTION_CELL_4)
    }
}
