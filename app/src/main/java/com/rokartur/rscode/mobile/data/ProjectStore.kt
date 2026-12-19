package com.rokartur.rscode.mobile.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class ProjectSession(val openPaths: List<String>, val activePath: String?)

class ProjectStore(context: Context) {

    private val prefs = context.getSharedPreferences("rscode_projects", Context.MODE_PRIVATE)

    fun loadProjects(): List<ProjectSummary> {
        val raw = prefs.getString(KEY_PROJECTS, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val item = array.optJSONObject(i) ?: continue
                    val id = item.optString("id")
                    val location = item.optString("location")
                    if (id.isBlank() || location.isBlank()) continue
                    add(
                        ProjectSummary(
                            id = id,
                            name = item.optString("name", "Project"),
                            location = location,
                            source = if (item.optString("source") == ProjectSource.EXTERNAL.name) {
                                ProjectSource.EXTERNAL
                            } else {
                                ProjectSource.INTERNAL
                            },
                            sample = item.optBoolean("sample", false),
                            lastOpened = item.optLong("lastOpened", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveProjects(projects: List<ProjectSummary>) {
        val array = JSONArray()
        projects.forEach { project ->
            array.put(
                JSONObject()
                    .put("id", project.id)
                    .put("name", project.name)
                    .put("location", project.location)
                    .put("source", project.source.name)
                    .put("sample", project.sample)
                    .put("lastOpened", project.lastOpened)
            )
        }
        prefs.edit().putString(KEY_PROJECTS, array.toString()).apply()
    }

    fun loadSession(projectId: String): ProjectSession? {
        val raw = prefs.getString(sessionKey(projectId), null) ?: return null
        return runCatching {
            val json = JSONObject(raw)
            val pathsArray = json.optJSONArray("paths") ?: JSONArray()
            val paths = buildList {
                for (i in 0 until pathsArray.length()) {
                    val path = pathsArray.optString(i)
                    if (path.isNotBlank()) add(path)
                }
            }
            val active = json.optString("active").takeIf { it.isNotBlank() }
            ProjectSession(paths, active)
        }.getOrNull()
    }

    fun saveSession(projectId: String, openPaths: List<String>, activePath: String?) {
        val json = JSONObject()
            .put("paths", JSONArray(openPaths))
            .put("active", activePath ?: "")
        prefs.edit().putString(sessionKey(projectId), json.toString()).apply()
    }

    fun removeSession(projectId: String) {
        prefs.edit().remove(sessionKey(projectId)).apply()
    }

    fun wasSeeded(): Boolean = prefs.getBoolean(KEY_SEEDED, false)

    fun markSeeded() {
        prefs.edit().putBoolean(KEY_SEEDED, true).apply()
    }

    private fun sessionKey(projectId: String) = "session_$projectId"

    private companion object {
        const val KEY_PROJECTS = "projects"
        const val KEY_SEEDED = "seeded"
    }
}
