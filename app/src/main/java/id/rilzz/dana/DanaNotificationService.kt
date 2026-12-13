
val prefs = getSharedPreferences("dana_config", MODE_PRIVATE)

val baseUrl = prefs.getString("server_url", "").orEmpty()
val endpoint = prefs.getString(
    "endpoint",
    "/api/notifications"
).orEmpty()

val token = prefs.getString("api_token", "").orEmpty()

if (!baseUrl.startsWith("https://") ||
    endpoint.isBlank() ||
    !endpoint.startsWith("/") ||
    token.isBlank()
) {
    return
}

val fullUrl = baseUrl.trimEnd('/') + endpoint

val payload = JSONObject().apply {
    put("source", "dana")
    put("package_name", sbn.packageName)
    put("notification_key", sbn.key)
    put("title", title)
    put("text", body)
    put("posted_at", Instant.ofEpochMilli(sbn.postTime).toString())
}.toString()

executor.execute {
    sendToApi(fullUrl, token, payload)
}
