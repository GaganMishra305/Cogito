package com.cogito.app.api

interface ApiKeyProvider {
    fun getApiKey(): String
    fun setApiKey(key: String)
    fun hasApiKey(): Boolean
    fun getSelectedModel(): String
    fun setSelectedModel(model: String)
}
