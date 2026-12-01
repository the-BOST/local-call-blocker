package com.localcallblocker.core.data.transfer

import com.localcallblocker.core.model.Action
import com.localcallblocker.core.model.Channel
import com.localcallblocker.core.model.MatchType
import com.localcallblocker.core.model.Profile
import com.localcallblocker.core.model.Rule
import com.localcallblocker.core.model.Schedule
import java.time.DayOfWeek
import java.time.LocalTime
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

const val TRANSFER_FORMAT = "localcallblocker/v1"

@Serializable
data class ExportDocument(
    val format: String = TRANSFER_FORMAT,
    val exportedAt: String,
    val profiles: List<ProfileDto> = emptyList(),
    val schedules: List<ScheduleDto> = emptyList(),
    val rules: List<RuleDto> = emptyList(),
)

@Serializable
data class ProfileDto(
    val id: Long,
    val name: String,
    val defaultAction: String,
    val isManualOverride: Boolean = false,
) {
    fun toModel() = Profile(id, name, runCatching { Action.valueOf(defaultAction) }.getOrDefault(Action.SILENCE), isManualOverride)
    companion object {
        fun from(p: Profile) = ProfileDto(p.id, p.name, p.defaultAction.name, p.isManualOverride)
    }
}

@Serializable
data class ScheduleDto(
    val id: Long,
    val profileId: Long,
    @SerialName("daysOfWeek") val days: List<Int>,
    val start: String, // "HH:mm"
    val end: String,   // "HH:mm"
    val enabled: Boolean,
) {
    fun toModel() = Schedule(
        id = id,
        profileId = profileId,
        daysOfWeek = days.mapNotNull { runCatching { DayOfWeek.of(it) }.getOrNull() }.toSet(),
        start = LocalTime.parse(start),
        end = LocalTime.parse(end),
        enabled = enabled,
    )
    companion object {
        fun from(s: Schedule) = ScheduleDto(
            id = s.id,
            profileId = s.profileId,
            days = s.daysOfWeek.map { it.value }.sorted(),
            start = "%02d:%02d".format(s.start.hour, s.start.minute),
            end = "%02d:%02d".format(s.end.hour, s.end.minute),
            enabled = s.enabled,
        )
    }
}

@Serializable
data class RuleDto(
    val id: Long = 0,
    val label: String,
    val matchType: String,
    val pattern: String,
    val action: String,
    val channel: String,
    val priority: Int,
    val enabled: Boolean,
    val profileId: Long? = null,
    val matchBody: Boolean = false,
) {
    fun toModel() = Rule(
        id = id,
        label = label,
        matchType = MatchType.valueOf(matchType),
        pattern = pattern,
        action = Action.valueOf(action),
        channel = Channel.valueOf(channel),
        priority = priority,
        enabled = enabled,
        profileId = profileId,
        matchBody = matchBody,
    )
    companion object {
        fun from(r: Rule) = RuleDto(
            id = r.id,
            label = r.label,
            matchType = r.matchType.name,
            pattern = r.pattern,
            action = r.action.name,
            channel = r.channel.name,
            priority = r.priority,
            enabled = r.enabled,
            profileId = r.profileId,
            matchBody = r.matchBody,
        )
    }
}

/** Stable identity used to detect duplicate rules on import. */
fun Rule.conflictKey(): String = "$matchType|$pattern|$channel|${profileId ?: ""}"
fun RuleDto.conflictKey(): String = "$matchType|$pattern|$channel|${profileId ?: ""}"
