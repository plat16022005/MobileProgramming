package com.group02.mobile.ui.screens.curriculum

import kotlin.math.ceil
import kotlin.math.roundToInt

enum class BattleVfxType {
    NONE,
    FOXFIRE_BURST,
    FOXFIRE_EXTINGUISH,
    LEAF_GUARD_BLOCK,
    LEAF_PIERCE,
    LEAF_TRAP_HIT,
    SHIBA_SHIELD_GAIN,
    SHIBA_SHIELD_BLOCK,
    SHIBA_COUNTER_SLASH,
    MANEKI_GOLD_RAIN,
    MANEKI_COIN_BACKFIRE,
    TENGU_WIND_SLASH,
    TENGU_GALE_HIT,
    DARUMA_SHIELD_RAISE,
    DARUMA_SHIELD_CRACK,
    DARUMA_SHIELD_SHATTER,
    DARUMA_SHOCKWAVE_HIT,
    KAPPA_TIDE_HEAL_PLAYER,
    KAPPA_WHIRLPOOL_HIT,
    COUNTER_PERFECT_STRIKE,
    COUNTER_GUARD_HALF
}

enum class CounterOutcome {
    PERFECT_COUNTER,
    HINT_GUARD,
    FAILED
}

data class BossSkillState(
    val maxHp: Float,
    val currentHp: Float,
    val playerMaxHp: Int = 100,
    val playerHp: Int = 100,
    val playerShield: Int = 0,
    val foxFireStacks: Int = 0,
    val shibaShieldsGranted: Int = 0,
    val manekiCoins: Int = 0,
    val manekiHealsUsed: Int = 0,
    val darumaPhase: Int = 1,
    val darumaShieldStacks: Int = 0,
    val kappaEbbStreak: Int = 0,
    val kappaHealsUsed: Int = 0,
    val lastSkillNote: String = "",
    val lastVfx: BattleVfxType = BattleVfxType.NONE,
    val lastHitDamagePct: Int = 0,
    val lastHitWasCrit: Boolean = false,
    val lastPlayerDamageTaken: Int = 0,
    val lastShieldAbsorbed: Int = 0,
    val lastBossBonusDamage: Int = 0,
    val lastPlayerHealedHp: Int = 0,
    val lastBossHealedPct: Int = 0,
    val pendingSpecialBonusDamage: Int = 0,
    val pendingSpecialBossHeal: Float = 0f,
    val pendingSpecialVfx: BattleVfxType = BattleVfxType.NONE,
    val pendingSpecialNote: String = ""
)

object BossSkillEngine {
    const val DEFAULT_PLAYER_MAX_HP = 100
    const val SHIBA_SHIELD_AMOUNT = 20
    const val MANEKI_HEAL_HP = 10
    const val DARUMA_HEAL_HP = 10
    const val KAPPA_HEAL_HP = 12

    fun initialBossSkillState(
        boss: ChapterBossMeta,
        playerMaxHp: Int = DEFAULT_PLAYER_MAX_HP
    ): BossSkillState {
        val safePlayerMaxHp = playerMaxHp.coerceAtLeast(1)
        val safeMaxHp = boss.maxHpPoints.coerceAtLeast(1f)
        return BossSkillState(
            maxHp = safeMaxHp,
            currentHp = safeMaxHp,
            playerMaxHp = safePlayerMaxHp,
            playerHp = safePlayerMaxHp,
            playerShield = 0
        )
    }

    fun baseMissDamage(totalQuestions: Int): Int {
        if (totalQuestions <= 0) return 15
        val required = ceil(totalQuestions * 0.70).toInt().coerceAtLeast(1)
        val maxAllowedMisses = (totalQuestions - required).coerceAtLeast(0) + 1
        return ceil(100.0 / maxAllowedMisses.toDouble()).toInt().coerceIn(12, 25)
    }

    fun isTanukiLeafTurn(questionIndex: Int): Boolean = (questionIndex + 1) % 3 == 0

    fun turnsUntilTanukiLeaf(questionIndex: Int): Int {
        val mod = (questionIndex + 1) % 3
        return if (mod == 0) 0 else 3 - mod
    }

    fun isKappaHighTide(questionIndex: Int): Boolean = (questionIndex / 2) % 2 == 0

    fun tenguWindSeconds(questionType: String): Int = when (questionType) {
        "sentence_build", "star_order", "match_pairs", "speaking_practice", "typing_input" -> 18
        else -> 11
    }

    fun shibaMultiplier(combo: Int): Float = when {
        combo <= 1 -> 0.75f
        combo == 2 -> 0.95f
        combo == 3 -> 1.15f
        combo == 4 -> 1.35f
        else -> 1.60f
    }

    fun resolveTurn(
        boss: ChapterBossMeta,
        state: BossSkillState,
        questionIndex: Int,
        totalQuestions: Int,
        ok: Boolean,
        prevCombo: Int,
        newCombo: Int,
        answeredInWind: Boolean,
        deferSpecialAttack: Boolean = false
    ): BossSkillState {
        val baseDmg = 100f / totalQuestions.coerceAtLeast(1).toFloat()
        val missBase = baseMissDamage(totalQuestions)

        // Dead Boss lock: never revive, heal, trigger skills, or deal bonus counter-attacks
        if (state.currentHp <= 0.001f) {
            if (ok) {
                return state.copy(
                    currentHp = 0f,
                    lastSkillNote = "Boss đã bị hạ gục · Bạn đang luyện thêm câu hỏi!",
                    lastVfx = BattleVfxType.NONE,
                    lastHitDamagePct = 0,
                    lastHitWasCrit = false,
                    lastPlayerDamageTaken = 0,
                    lastShieldAbsorbed = 0,
                    lastBossBonusDamage = 0,
                    lastPlayerHealedHp = 0,
                    lastBossHealedPct = 0
                )
            }
            val shieldAbsorbedOnly = minOf(state.playerShield, missBase)
            val nextShield = state.playerShield - shieldAbsorbedOnly
            val dmgTaken = missBase - shieldAbsorbedOnly
            val nextPlayerHp = (state.playerHp - dmgTaken).coerceAtLeast(0)
            val noteDead = if (shieldAbsorbedOnly > 0) {
                if (dmgTaken == 0) {
                    "Giáp đỡ trọn $shieldAbsorbedOnly HP!"
                } else {
                    "Giáp đỡ $shieldAbsorbedOnly HP · mất $dmgTaken HP!"
                }
            } else {
                "Boss đã bị hạ gục · Bạn vẫn bị trừ $dmgTaken HP vì trả lời sai."
            }
            return state.copy(
                currentHp = 0f,
                playerHp = nextPlayerHp,
                playerShield = nextShield,
                lastSkillNote = noteDead,
                lastVfx = if (shieldAbsorbedOnly > 0) BattleVfxType.SHIBA_SHIELD_BLOCK else BattleVfxType.NONE,
                lastHitDamagePct = 0,
                lastHitWasCrit = false,
                lastPlayerDamageTaken = dmgTaken,
                lastShieldAbsorbed = shieldAbsorbedOnly,
                lastBossBonusDamage = 0,
                lastPlayerHealedHp = 0,
                lastBossHealedPct = 0
            )
        }

        var hp = state.currentHp
        var playerHp = state.playerHp
        var playerShield = state.playerShield
        var foxFire = state.foxFireStacks
        var shibaGranted = state.shibaShieldsGranted
        var coins = state.manekiCoins
        var manekiHeals = state.manekiHealsUsed
        var darumaPhase = state.darumaPhase
        var darumaShield = state.darumaShieldStacks
        var kappaEbbStreak = state.kappaEbbStreak
        var kappaHeals = state.kappaHealsUsed

        var damage = 0f
        var bossHealed = 0f
        var playerHealed = 0
        var playerDmgTaken = 0
        var shieldAbsorbed = 0
        var bossBonusDmg = 0
        var wasCrit = false
        var vfx = BattleVfxType.NONE
        var note = ""

        var pendingBonus = 0
        var pendingHeal = 0f
        var pendingVfx = BattleVfxType.NONE
        var pendingNote = ""

        if (ok) {
            when (boss.skillId) {
                BossSkillId.KITSUNE_FOXFIRE -> {
                    if (newCombo >= 2 && foxFire > 0) {
                        foxFire--
                        damage = baseDmg * 1.10f
                        vfx = BattleVfxType.FOXFIRE_EXTINGUISH
                        note = "Chuỗi đúng dập tắt 1 tầng Hồ Hỏa (110% ST · còn $foxFire/3)!"
                    } else if (foxFire == 0) {
                        damage = baseDmg * 1.20f
                        wasCrit = true
                        note = "Không có Hồ Hỏa · Đòn chuẩn xác (120% ST)!"
                    } else {
                        damage = baseDmg
                        note = "Đang có $foxFire/3 tầng Hồ Hỏa · Đúng 2 câu liền để dập lửa."
                    }
                }

                BossSkillId.TANUKI_LEAF_GUARD -> {
                    if (isTanukiLeafTurn(questionIndex)) {
                        if (newCombo >= 2) {
                            damage = baseDmg * 1.50f
                            wasCrit = true
                            vfx = BattleVfxType.LEAF_PIERCE
                            note = "Chuỗi ≥2 xuyên thủng Lá Phép (150% ST)!"
                        } else {
                            damage = baseDmg * 0.65f
                            vfx = BattleVfxType.LEAF_GUARD_BLOCK
                            note = "Lá Phép cản đòn (còn 65% ST) · Giữ chuỗi để xuyên lá!"
                        }
                    } else {
                        damage = baseDmg
                    }
                }

                BossSkillId.SHIBA_COMBO_BLADE -> {
                    val mult = shibaMultiplier(newCombo)
                    damage = baseDmg * mult
                    wasCrit = newCombo >= 4
                    val multPct = (mult * 100f).roundToInt()
                    if (newCombo > 0 && newCombo % 4 == 0 && shibaGranted < 2) {
                        playerShield = SHIBA_SHIELD_AMOUNT
                        shibaGranted++
                        vfx = BattleVfxType.SHIBA_SHIELD_GAIN
                        note = "Chuỗi $newCombo ($multPct% ST) · Nhận +$SHIBA_SHIELD_AMOUNT Giáp!"
                    } else if (newCombo >= 2) {
                        note = "Khí Thế chuỗi $newCombo · Gây $multPct% ST!"
                    } else {
                        note = "Đòn mở đầu (75% ST) · Câu tiếp lên 95%!"
                    }
                }

                BossSkillId.MANEKI_LUCKY_POT -> {
                    damage = baseDmg * 0.90f
                    coins++
                    if (coins >= 4) {
                        coins = 0
                        damage += 6.5f
                        wasCrit = true
                        vfx = BattleVfxType.MANEKI_GOLD_RAIN
                        if (manekiHeals < 2) {
                            val before = playerHp
                            playerHp = (playerHp + MANEKI_HEAL_HP).coerceAtMost(state.playerMaxHp)
                            playerHealed = playerHp - before
                            manekiHeals++
                            note = if (playerHealed > 0) {
                                "Mưa Vàng bùng nổ · Sát thương lớn và hồi +$playerHealed HP!"
                            } else {
                                "Mưa Vàng bùng nổ · Gây thêm sát thương lớn!"
                            }
                        } else {
                            note = "Mưa Vàng bùng nổ · Gây thêm sát thương lớn!"
                        }
                    } else {
                        note = "Hũ Vàng +1 đồng ($coins/4)."
                    }
                }

                BossSkillId.TENGU_WIND_PRESSURE -> {
                    if (answeredInWind) {
                        damage = baseDmg * 1.22f
                        wasCrit = true
                        vfx = BattleVfxType.TENGU_WIND_SLASH
                        note = "Thuận Phong · Chém gió gây 122% ST!"
                    } else {
                        damage = baseDmg * 0.94f
                        note = "Ngược Gió · Gây 94% ST."
                    }
                }

                BossSkillId.DARUMA_UNYIELDING -> {
                    when (darumaPhase) {
                        1 -> {
                            damage = baseDmg * 0.88f
                            val nextHp = (hp - damage).coerceAtLeast(0f)
                            if (nextHp <= state.maxHp * 0.70f) {
                                darumaPhase = 2
                                darumaShield = 3
                                vfx = BattleVfxType.DARUMA_SHIELD_RAISE
                                note = "Daruma bật Khiên Bất Khuất 3 tầng!"
                            } else {
                                note = "Giai đoạn 1 · Daruma cứng cáp (88% ST)."
                            }
                        }

                        2 -> {
                            darumaShield = (darumaShield - 1).coerceAtLeast(0)
                            damage = 3.5f
                            if (darumaShield == 0) {
                                darumaPhase = 3
                                damage += 6.5f
                                wasCrit = true
                                vfx = BattleVfxType.DARUMA_SHIELD_SHATTER
                                val before = playerHp
                                playerHp = (playerHp + DARUMA_HEAL_HP).coerceAtMost(state.playerMaxHp)
                                playerHealed = playerHp - before
                                note = if (playerHealed > 0) {
                                    "Vỡ Khiên · Phá Thế (140% ST) và hồi +$playerHealed HP!"
                                } else {
                                    "Vỡ Khiên · Daruma vào Phá Thế (140% ST)!"
                                }
                            } else {
                                vfx = BattleVfxType.DARUMA_SHIELD_CRACK
                                note = "Rạn Khiên Bất Khuất (còn $darumaShield/3 tầng)."
                            }
                        }

                        else -> {
                            damage = baseDmg * 1.40f
                            wasCrit = true
                            note = "Daruma đang Phá Thế · Gây 140% ST!"
                        }
                    }
                }

                BossSkillId.KAPPA_TIDE_CYCLE -> {
                    if (isKappaHighTide(questionIndex)) {
                        damage = baseDmg * 0.85f
                        kappaEbbStreak = 0
                        note = "Nước Lên cản đòn (85% ST)."
                    } else {
                        damage = baseDmg * 1.45f
                        wasCrit = true
                        kappaEbbStreak++
                        if (kappaEbbStreak >= 2) {
                            kappaEbbStreak = 0
                            if (kappaHeals < 2) {
                                val before = playerHp
                                playerHp = (playerHp + KAPPA_HEAL_HP).coerceAtMost(state.playerMaxHp)
                                playerHealed = playerHp - before
                                kappaHeals++
                                vfx = BattleVfxType.KAPPA_TIDE_HEAL_PLAYER
                                note = if (playerHealed > 0) {
                                    "Nước Rút chuẩn nhịp · 145% ST và hồi +$playerHealed HP!"
                                } else {
                                    "Nước Rút chuẩn nhịp · Gây 145% ST!"
                                }
                            } else {
                                note = "Nước Rút chuẩn nhịp · Gây 145% ST!"
                            }
                        } else {
                            note = "Nước Rút lộ sơ hở · Gây 145% ST!"
                        }
                    }
                }
            }

            hp = (hp - damage).coerceAtLeast(0f)
        } else {
            kappaEbbStreak = 0
            when (boss.skillId) {
                BossSkillId.KITSUNE_FOXFIRE -> {
                    foxFire++
                    if (foxFire >= 3) {
                        foxFire = 0
                        if (deferSpecialAttack) {
                            pendingHeal = 4.0f
                        } else {
                            val before = hp
                            hp = (hp + 4.0f).coerceAtMost(state.maxHp)
                            bossHealed = hp - before
                        }
                        bossBonusDmg = 12
                        vfx = BattleVfxType.FOXFIRE_BURST
                        note = "Đại Hồ Hỏa bùng nổ · Đốt thêm -12 HP và Boss hồi máu!"
                    } else {
                        note = "Kitsune tích +1 tầng Hồ Hỏa ($foxFire/3)."
                    }
                }

                BossSkillId.TANUKI_LEAF_GUARD -> {
                    if (isTanukiLeafTurn(questionIndex)) {
                        bossBonusDmg = 7
                        vfx = BattleVfxType.LEAF_TRAP_HIT
                        note = "Bẫy Lá Phép phát nổ · Gây thêm -7 HP!"
                    }
                }

                BossSkillId.SHIBA_COMBO_BLADE -> {
                    if (prevCombo >= 3) {
                        bossBonusDmg = 10
                        vfx = BattleVfxType.SHIBA_COUNTER_SLASH
                        note = "Nhất Kiếm Phản Kích khi đứt chuỗi · Gây thêm -10 HP!"
                    }
                }

                BossSkillId.MANEKI_LUCKY_POT -> {
                    if (coins >= 2) {
                        bossBonusDmg = 10
                        vfx = BattleVfxType.MANEKI_COIN_BACKFIRE
                        note = "Hũ Vàng phản phệ · Gây thêm -10 HP!"
                    }
                    coins = (coins - 1).coerceAtLeast(0)
                    if (note.isEmpty()) {
                        note = "Hũ Vàng rơi 1 đồng (còn $coins/4)."
                    }
                }

                BossSkillId.TENGU_WIND_PRESSURE -> {
                    if (!answeredInWind) {
                        bossBonusDmg = 7
                        vfx = BattleVfxType.TENGU_GALE_HIT
                        note = "Phong Nhận cắt gió · Gây thêm -7 HP!"
                    }
                }

                BossSkillId.DARUMA_UNYIELDING -> {
                    if (darumaPhase == 2) {
                        bossBonusDmg = 11
                        vfx = BattleVfxType.DARUMA_SHOCKWAVE_HIT
                        note = "Khiên Bất Khuất phản chấn · Gây thêm -11 HP!"
                    }
                }

                BossSkillId.KAPPA_TIDE_CYCLE -> {
                    if (isKappaHighTide(questionIndex)) {
                        if (deferSpecialAttack) {
                            pendingHeal = 2.0f
                        } else {
                            val before = hp
                            hp = (hp + 2.0f).coerceAtMost(state.maxHp)
                            bossHealed = hp - before
                        }
                        bossBonusDmg = 9
                        vfx = BattleVfxType.KAPPA_WHIRLPOOL_HIT
                        note = "Xoáy Nước cuốn trôi · Gây thêm -9 HP và Boss hồi máu!"
                    }
                }
            }

            if (deferSpecialAttack && bossBonusDmg > 0) {
                pendingBonus = bossBonusDmg
                pendingVfx = vfx
                pendingNote = note

                val totalIncoming = missBase
                shieldAbsorbed = minOf(playerShield, totalIncoming)
                playerShield -= shieldAbsorbed
                playerDmgTaken = totalIncoming - shieldAbsorbed
                playerHp = (playerHp - playerDmgTaken).coerceAtLeast(0)

                bossBonusDmg = 0
                vfx = if (shieldAbsorbed > 0) BattleVfxType.SHIBA_SHIELD_BLOCK else BattleVfxType.NONE
                note = "⚡ Boss tung chiêu đặc biệt (-$pendingBonus HP) · Chuẩn bị Phản Đòn!"
            } else {
                val totalIncoming = missBase + bossBonusDmg
                shieldAbsorbed = minOf(playerShield, totalIncoming)
                playerShield -= shieldAbsorbed
                playerDmgTaken = totalIncoming - shieldAbsorbed
                playerHp = (playerHp - playerDmgTaken).coerceAtLeast(0)

                if (shieldAbsorbed > 0) {
                    if (vfx == BattleVfxType.NONE) {
                        vfx = BattleVfxType.SHIBA_SHIELD_BLOCK
                    }
                    val shieldMsg = if (playerDmgTaken == 0) {
                        "Giáp đỡ trọn $shieldAbsorbed HP!"
                    } else {
                        "Giáp đỡ $shieldAbsorbed HP · mất $playerDmgTaken HP!"
                    }
                    note = if (note.isNotBlank()) "$note ($shieldMsg)" else shieldMsg
                }
            }
        }

        val hitPct = if (ok) ((damage / state.maxHp) * 100f).roundToInt().coerceAtLeast(1) else 0
        val healedPct = if (bossHealed > 0f) ((bossHealed / state.maxHp) * 100f).roundToInt().coerceAtLeast(1) else 0

        return state.copy(
            currentHp = hp,
            playerHp = playerHp,
            playerShield = playerShield,
            foxFireStacks = foxFire,
            shibaShieldsGranted = shibaGranted,
            manekiCoins = coins,
            manekiHealsUsed = manekiHeals,
            darumaPhase = darumaPhase,
            darumaShieldStacks = darumaShield,
            kappaEbbStreak = kappaEbbStreak,
            kappaHealsUsed = kappaHeals,
            lastSkillNote = note,
            lastVfx = vfx,
            lastHitDamagePct = hitPct,
            lastHitWasCrit = wasCrit,
            lastPlayerDamageTaken = playerDmgTaken,
            lastShieldAbsorbed = shieldAbsorbed,
            lastBossBonusDamage = bossBonusDmg,
            lastPlayerHealedHp = playerHealed,
            lastBossHealedPct = healedPct,
            pendingSpecialBonusDamage = pendingBonus,
            pendingSpecialBossHeal = pendingHeal,
            pendingSpecialVfx = pendingVfx,
            pendingSpecialNote = pendingNote
        )
    }

    /**
     * Resolves a deferred Boss Special Attack after the timed Counter-Attack ("Phản Đòn").
     * - PERFECT_COUNTER (no hint): blocks 100% of special damage & Boss heal, deals flat base damage
     *   back to Boss WITHOUT triggering or charging any Boss passive stacks.
     * - HINT_GUARD (used hint): cuts special damage & Boss heal by 50%.
     * - FAILED (wrong / timeout / skip): applies full special damage & Boss heal.
     */
    fun resolveSpecialCounter(
        state: BossSkillState,
        totalQuestions: Int,
        outcome: CounterOutcome
    ): BossSkillState {
        val bonus = state.pendingSpecialBonusDamage
        val heal = state.pendingSpecialBossHeal
        if (bonus <= 0) {
            return state.copy(
                pendingSpecialBonusDamage = 0,
                pendingSpecialBossHeal = 0f,
                pendingSpecialVfx = BattleVfxType.NONE,
                pendingSpecialNote = ""
            )
        }
        val baseDmg = 100f / totalQuestions.coerceAtLeast(1).toFloat()

        return when (outcome) {
            CounterOutcome.PERFECT_COUNTER -> {
                val nextBossHp = (state.currentHp - baseDmg).coerceAtLeast(0f)
                val hitPct = ((baseDmg / state.maxHp) * 100f).roundToInt().coerceAtLeast(1)
                state.copy(
                    currentHp = nextBossHp,
                    lastHitDamagePct = hitPct,
                    lastHitWasCrit = false,
                    lastBossBonusDamage = 0,
                    lastBossHealedPct = 0,
                    lastVfx = BattleVfxType.COUNTER_PERFECT_STRIKE,
                    lastSkillNote = "⚡ Phản đòn hoàn hảo! Chặn trọn -$bonus HP chiêu Boss và phản công -$hitPct% HP Boss!",
                    pendingSpecialBonusDamage = 0,
                    pendingSpecialBossHeal = 0f,
                    pendingSpecialVfx = BattleVfxType.NONE,
                    pendingSpecialNote = ""
                )
            }

            CounterOutcome.HINT_GUARD -> {
                val reducedBonus = (bonus * 0.5f).roundToInt().coerceAtLeast(1)
                val shieldAbs = minOf(state.playerShield, reducedBonus)
                val nextShield = state.playerShield - shieldAbs
                val actualBonusDmg = reducedBonus - shieldAbs
                val nextPlayerHp = (state.playerHp - actualBonusDmg).coerceAtLeast(0)
                val halfHeal = if (heal > 0f) heal * 0.5f else 0f
                val nextBossHp = (state.currentHp + halfHeal).coerceAtMost(state.maxHp)
                val healedPct = if (halfHeal > 0f) ((halfHeal / state.maxHp) * 100f).roundToInt().coerceAtLeast(1) else 0
                state.copy(
                    currentHp = nextBossHp,
                    playerHp = nextPlayerHp,
                    playerShield = nextShield,
                    lastHitDamagePct = 0,
                    lastHitWasCrit = false,
                    lastPlayerDamageTaken = state.lastPlayerDamageTaken + actualBonusDmg,
                    lastShieldAbsorbed = state.lastShieldAbsorbed + shieldAbs,
                    lastBossBonusDamage = reducedBonus,
                    lastBossHealedPct = healedPct,
                    lastVfx = BattleVfxType.COUNTER_GUARD_HALF,
                    lastSkillNote = "Đỡ đòn (dùng gợi ý) · Giảm 50% sát thương chiêu Boss (chỉ nhận -$reducedBonus HP)!",
                    pendingSpecialBonusDamage = 0,
                    pendingSpecialBossHeal = 0f,
                    pendingSpecialVfx = BattleVfxType.NONE,
                    pendingSpecialNote = ""
                )
            }

            CounterOutcome.FAILED -> {
                val shieldAbs = minOf(state.playerShield, bonus)
                val nextShield = state.playerShield - shieldAbs
                val actualBonusDmg = bonus - shieldAbs
                val nextPlayerHp = (state.playerHp - actualBonusDmg).coerceAtLeast(0)
                val nextBossHp = (state.currentHp + heal).coerceAtMost(state.maxHp)
                val healedPct = if (heal > 0f) ((heal / state.maxHp) * 100f).roundToInt().coerceAtLeast(1) else 0
                state.copy(
                    currentHp = nextBossHp,
                    playerHp = nextPlayerHp,
                    playerShield = nextShield,
                    lastHitDamagePct = 0,
                    lastHitWasCrit = false,
                    lastPlayerDamageTaken = state.lastPlayerDamageTaken + actualBonusDmg,
                    lastShieldAbsorbed = state.lastShieldAbsorbed + shieldAbs,
                    lastBossBonusDamage = bonus,
                    lastBossHealedPct = healedPct,
                    lastVfx = state.pendingSpecialVfx,
                    lastSkillNote = state.pendingSpecialNote,
                    pendingSpecialBonusDamage = 0,
                    pendingSpecialBossHeal = 0f,
                    pendingSpecialVfx = BattleVfxType.NONE,
                    pendingSpecialNote = ""
                )
            }
        }
    }
}
