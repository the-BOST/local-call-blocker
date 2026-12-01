package com.localcallblocker.core.data.db

import com.localcallblocker.core.model.Action
import com.localcallblocker.core.model.BlockEvent
import com.localcallblocker.core.model.Channel
import com.localcallblocker.core.model.MatchType
import com.localcallblocker.core.model.Profile
import com.localcallblocker.core.model.Rule
import com.localcallblocker.core.model.Schedule
import java.time.DayOfWeek
import java.time.LocalTime

// Enums are stored by name; unknown values map to a safe fallback rather than
// throwing (defensive against a corrupted row).

internal fun String.toAction(): Action =
    runCatching { Action.valueOf(this) }.getOrDefault(Action.SILENCE)

internal fun String.toChannel(): Channel =
    runCatching { Channel.valueOf(this) }.getOrDefault(Channel.BOTH)

internal fun String.toMatchType(): MatchType =
    runCatching { MatchType.valueOf(this) }.getOrDefault(MatchType.EXACT)

internal fun Int.toDaysOfWeek(): Set<DayOfWeek> =
    DayOfWeek.entries.filter { (this shr (it.value - 1)) and 1 == 1 }.toSet()

internal fun Set<DayOfWeek>.toDaysMask(): Int =
    fold(0) { acc, d -> acc or (1 shl (d.value - 1)) }

// --- Rule ---

fun RuleEntity.toModel(): Rule = Rule(
    id = id,
    label = label,
    matchType = matchType.toMatchType(),
    pattern = pattern,
    action = action.toAction(),
    channel = channel.toChannel(),
    priority = priority,
    enabled = enabled,
    profileId = profileId,
    matchBody = matchBody,
)

fun Rule.toEntity(): RuleEntity = RuleEntity(
    id = id,
    label = label,
    matchType = matchType.name,
    pattern = pattern,
    action = action.name,
    channel = channel.name,
    priority = priority,
    enabled = enabled,
    profileId = profileId,
    matchBody = matchBody,
)

// --- Profile ---

fun ProfileEntity.toModel(): Profile = Profile(
    id = id,
    name = name,
    defaultAction = defaultAction.toAction(),
    isManualOverride = isManualOverride,
)

fun Profile.toEntity(): ProfileEntity = ProfileEntity(
    id = id,
    name = name,
    defaultAction = defaultAction.name,
    isManualOverride = isManualOverride,
)

// --- Schedule ---

fun ScheduleEntity.toModel(): Schedule = Schedule(
    id = id,
    profileId = profileId,
    daysOfWeek = daysMask.toDaysOfWeek(),
    start = LocalTime.ofSecondOfDay(startSecond.toLong()),
    end = LocalTime.ofSecondOfDay(endSecond.toLong()),
    enabled = enabled,
)

fun Schedule.toEntity(): ScheduleEntity = ScheduleEntity(
    id = id,
    profileId = profileId,
    daysMask = daysOfWeek.toDaysMask(),
    startSecond = start.toSecondOfDay(),
    endSecond = end.toSecondOfDay(),
    enabled = enabled,
)

// --- BlockEvent ---

fun BlockEventEntity.toModel(): BlockEvent = BlockEvent(
    id = id,
    timestampMillis = timestampMillis,
    channel = channel.toChannel(),
    normalizedNumber = normalizedNumber,
    rawNumber = rawNumber,
    verdict = verdict.toAction(),
    matchedRuleId = matchedRuleId,
    matchedRuleLabel = matchedRuleLabel,
    evalMicros = evalMicros,
    profileId = profileId,
    profileName = profileName,
    failureMarker = failureMarker,
)

fun BlockEvent.toEntity(): BlockEventEntity = BlockEventEntity(
    id = id,
    timestampMillis = timestampMillis,
    channel = channel.name,
    normalizedNumber = normalizedNumber,
    rawNumber = rawNumber,
    verdict = verdict.name,
    matchedRuleId = matchedRuleId,
    matchedRuleLabel = matchedRuleLabel,
    evalMicros = evalMicros,
    profileId = profileId,
    profileName = profileName,
    failureMarker = failureMarker,
)
