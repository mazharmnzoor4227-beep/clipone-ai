package com.clipone.app.data.templates

import com.google.gson.annotations.SerializedName

data class TemplateSpec(
    val id: String,
    val name: String,
    val type: String, // caption | layout
    val fontFamily: String? = null,
    @SerializedName("fontWeight") val fontWeight: String? = null,
    val fontSize: Int? = null,
    val textColor: String? = null,
    @SerializedName("activeWordColor") val activeWordColor: String? = null,
    val strokeColor: String? = null,
    val strokeWidth: Int? = null,
    val position: String? = null,
    val animation: String? = null,
    val backgroundStyle: String? = null,
    @SerializedName("previewImageUrl") val previewImageUrl: String? = null
)

data class TemplatePack(val version: Int, val templates: List<TemplateSpec>)
