package org.fossify.messages.organizer

import android.content.Context
import org.json.JSONObject

/**
 * The bundled starter messages, your corrections and the lists from your own server. Only word counts are
 * kept for learning, not message text.
 */
object ClassifierStore {
    private const val PREFS = "organizer_classifier"
    private const val YOURS = "yours"
    private const val SHARED = "shared"
    private const val SEED = "organizer_seed.csv"

    /** Your corrections count for more than the shared model. */
    private const val YOUR_WEIGHT = 3

    private var cached: ClassifierData? = null

    @Synchronized
    fun data(context: Context): ClassifierData = cached ?: load(context).also { cached = it }

    fun classify(context: Context, sender: String, body: String) = SmartClassifier.classify(sender, body, data(context))

    @Synchronized
    fun learn(context: Context, sender: String, body: String, folder: OrganizerFolder) {
        val yours = read(context, YOURS)
        yours.child("senders").put(SmartClassifier.senderKey(sender), folder.name)
        val docs = yours.child("docs")
        docs.put(folder.name, docs.optInt(folder.name) + 1)
        val words = yours.child("words")
        Tokenizer.tokens(body).forEach {
            val counts = words.child(it)
            counts.put(folder.name, counts.optInt(folder.name) + 1)
        }
        write(context, YOURS, yours)
    }

    /** Throws if [json] is not a model, leaving the previous one in place. */
    @Synchronized
    fun saveShared(context: Context, json: String) {
        val model = JSONObject(json)
        require(model.has("docs") && model.has("words") && model.has("senders"))
        write(context, SHARED, model)
    }

    private fun load(context: Context): ClassifierData {
        val yours = read(context, YOURS)
        val shared = read(context, SHARED)
        val seed = context.assets.open(SEED).bufferedReader().useLines(SeedData::model)
        val docs = seed.docs.toMutableMap()
        val words = seed.words.mapValuesTo(mutableMapOf()) { it.value.toMutableMap() }
        listOf(shared to 1, yours to YOUR_WEIGHT).forEach { (source, weight) ->
            source.optJSONObject("docs")?.let { addCounts(docs, it, weight) }
            source.optJSONObject("words")?.let { all ->
                all.keys().forEach { word -> addCounts(words.getOrPut(word) { mutableMapOf() }, all.getJSONObject(word), weight) }
            }
        }
        return ClassifierData(senders(yours), senders(shared), WordModel(docs, words))
    }

    private fun addCounts(into: MutableMap<OrganizerFolder, Int>, counts: JSONObject, weight: Int) {
        counts.keys().forEach { name ->
            val folder = folderOf(name) ?: return@forEach
            into[folder] = (into[folder] ?: 0) + counts.getInt(name) * weight
        }
    }

    private fun senders(source: JSONObject): Map<String, OrganizerFolder> {
        val senders = source.optJSONObject("senders") ?: return emptyMap()
        return senders.keys().asSequence()
            .mapNotNull { key -> folderOf(senders.getString(key))?.let { key to it } }
            .toMap()
    }

    private fun folderOf(name: String) = OrganizerFolder.entries.firstOrNull { it.name == name }

    private fun JSONObject.child(name: String) = optJSONObject(name) ?: JSONObject().also { put(name, it) }

    private fun read(context: Context, key: String) =
        JSONObject(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(key, null) ?: "{}")

    private fun write(context: Context, key: String, value: JSONObject) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(key, value.toString()).apply()
        cached = null
    }
}
