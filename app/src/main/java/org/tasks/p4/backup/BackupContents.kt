package org.tasks.p4.backup

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import org.tasks.backup.TaskBackup
import org.tasks.data.entity.CaldavAccount
import org.tasks.data.entity.CaldavCalendar
import org.tasks.data.entity.Filter
import org.tasks.data.entity.Place
import org.tasks.data.entity.TagData
import org.tasks.data.entity.TaskAttachment
import org.tasks.data.entity.TaskListMetadata
import org.tasks.extensions.lenientJson

/** What a backup file has inside. It is read completely before anything is changed in the app. */
class BackupContents(
    /** Name and version of the app that made it, or null before to do [p4] 0.9. */
    val app: String?,
    val time: Long?,
    /** Null if the file has only settings. */
    val tasks: Int?,
    val hasSettings: Boolean,
) {
    val isEmpty: Boolean get() = tasks == null && !hasSettings

    companion object {
        private val SETTINGS = listOf("intPrefs", "longPrefs", "stringPrefs", "boolPrefs", "setPrefs")

        /** Throws an exception if this is not a backup of this app or if it is damaged. */
        fun read(text: String): BackupContents {
            val root = lenientJson.parseToJsonElement(text).jsonObject
            root.getValue("version").jsonPrimitive.int
            val data = root.getValue("data").jsonObject
            data.check<Place>("places")
            data.check<TagData>("tags")
            data.check<Filter>("filters")
            data.check<CaldavAccount>("caldavAccounts")
            data.check<CaldavCalendar>("caldavCalendars")
            data.check<TaskListMetadata>("taskListMetadata")
            data.check<TaskAttachment>("taskAttachments")
            data["intPrefs"]?.let { lenientJson.decodeFromJsonElement<Map<String, Int>>(it) }
            data["longPrefs"]?.let { lenientJson.decodeFromJsonElement<Map<String, Long>>(it) }
            data["stringPrefs"]?.let { lenientJson.decodeFromJsonElement<Map<String, String>>(it) }
            data["boolPrefs"]?.let { lenientJson.decodeFromJsonElement<Map<String, Boolean>>(it) }
            data["setPrefs"]?.let { lenientJson.decodeFromJsonElement<Map<String, Set<String>>>(it) }
            return BackupContents(
                app = root["app"]?.jsonPrimitive?.content,
                time = root["timestamp"]?.jsonPrimitive?.longOrNull,
                tasks = data.check<TaskBackup>("tasks"),
                hasSettings = SETTINGS.any { data[it]?.jsonObject?.isNotEmpty() == true },
            )
        }

        private inline fun <reified T> JsonObject.check(name: String): Int? =
            get(name)?.jsonArray?.onEach { element: JsonElement -> lenientJson.decodeFromJsonElement<T>(element) }?.size
    }
}
