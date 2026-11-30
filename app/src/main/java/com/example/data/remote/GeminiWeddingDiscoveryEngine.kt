package com.example.data.remote

import android.util.Log
import com.example.core.GeoUtils
import com.example.domain.model.LocationInfo
import com.example.domain.model.PublicVenue
import com.example.domain.model.VerificationStatus
import com.example.domain.model.WeddingEvent
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.time.LocalDate

class GeminiWeddingDiscoveryEngine {

    private val eventItemSchema = Schema.obj(
        properties = mapOf(
            "brideName" to Schema.string(
                description = "Bride's name ONLY if explicitly publicly disclosed in the source. Otherwise null.",
                nullable = true
            ),
            "groomName" to Schema.string(
                description = "Groom's name ONLY if explicitly publicly disclosed in the source. Otherwise null.",
                nullable = true
            ),
            "weddingDate" to Schema.string(
                description = "Event date in ISO YYYY-MM-DD format strictly from the source."
            ),
            "weddingTime" to Schema.string(
                description = "Wedding time if publicly disclosed (e.g. 07:30 PM), otherwise null.",
                nullable = true
            ),
            "marriageLawnName" to Schema.string(
                description = "Marriage lawn or garden name if disclosed, otherwise null.",
                nullable = true
            ),
            "banquetHallName" to Schema.string(
                description = "Banquet hall or hotel venue name if disclosed, otherwise null.",
                nullable = true
            ),
            "venueAddress" to Schema.string(
                description = "Full public venue address as stated in the source."
            ),
            "city" to Schema.string(description = "City name"),
            "district" to Schema.string(description = "District name"),
            "sourceUrl" to Schema.string(
                description = "Exact source URL from the provided public documents."
            ),
            "sourceTitle" to Schema.string(
                description = "Title of the public announcement or listing."
            ),
            "sourcePublishedDate" to Schema.string(
                description = "Date the source was published or updated if known, else null.",
                nullable = true
            ),
            "isConfirmedPublicAnnouncement" to Schema.boolean(
                description = "True ONLY if the source clearly confirms a specific wedding event with valid date and venue; false if uncertain or partial."
            ),
            "verificationNotes" to Schema.string(
                description = "Short factual note on verification and any missing public details."
            )
        ),
        optionalProperties = listOf(
            "brideName",
            "groomName",
            "weddingTime",
            "marriageLawnName",
            "banquetHallName",
            "sourcePublishedDate"
        )
    )

    private val discoveryResponseSchema = Schema.obj(
        properties = mapOf(
            "events" to Schema.array(
                items = eventItemSchema,
                description = "List of ONLY real, publicly disclosed wedding events found in the provided sources. Return empty array if none are real."
            ),
            "summaryNote" to Schema.string(
                description = "Brief factual summary of what public wedding event information was or was not found."
            )
        )
    )

    private val extractionModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = discoveryResponseSchema
                temperature = 0.1f
            }
        )
    }

    suspend fun extractVerifiedWeddings(
        location: LocationInfo,
        radiusKm: Int,
        customQuery: String?,
        webDocuments: List<PublicWebDocument>,
        nearbyVenues: List<PublicVenue>
    ): Pair<List<WeddingEvent>, String> {
        if (webDocuments.isEmpty()) {
            return emptyList<WeddingEvent>() to
                "No public wedding event announcements were returned from web sources for ${location.city}."
        }

        val today = LocalDate.now()
        val prompt = buildPrompt(location, radiusKm, customQuery, webDocuments, nearbyVenues, today)

        try {
            val response = withTimeout(60_000L) {
                extractionModel.generateContent(prompt)
            }
            val rawJson = response.text
                ?: throw IllegalStateException("AI model returned an empty response.")

            val root = JSONObject(rawJson)
            val summaryNote = root.optString("summaryNote")
            val eventsArray = root.optJSONArray("events") ?: return emptyList<WeddingEvent>() to summaryNote

            val validUrls = webDocuments.map { it.sourceUrl }.toSet()
            val extracted = mutableListOf<WeddingEvent>()

            for (i in 0 until eventsArray.length()) {
                val obj = eventsArray.optJSONObject(i) ?: continue
                val sourceUrl = obj.optString("sourceUrl").trim()
                if (sourceUrl.isBlank() || sourceUrl !in validUrls) {
                    // Reject any hallucinated URL not present in our fetched public sources
                    continue
                }

                val weddingDateStr = obj.optString("weddingDate").trim()
                val parsedDate = GeoUtils.parseLocalDateOrNull(weddingDateStr) ?: continue

                val brideName = obj.optString("brideName").takeIf { it.isNotBlank() && it != "null" }
                    ?.let { GeoUtils.redactPhoneNumbers(it) }
                val groomName = obj.optString("groomName").takeIf { it.isNotBlank() && it != "null" }
                    ?.let { GeoUtils.redactPhoneNumbers(it) }
                val weddingTime = obj.optString("weddingTime").takeIf { it.isNotBlank() && it != "null" }
                val lawnName = obj.optString("marriageLawnName").takeIf { it.isNotBlank() && it != "null" }
                val banquetName = obj.optString("banquetHallName").takeIf { it.isNotBlank() && it != "null" }
                val venueAddress = GeoUtils.redactPhoneNumbers(obj.optString("venueAddress").trim())
                val city = obj.optString("city").ifBlank { location.city }
                val district = obj.optString("district").ifBlank { location.district }
                val sourceTitle = obj.optString("sourceTitle").ifBlank { "Public Source" }
                val publishedDate = obj.optString("sourcePublishedDate")
                    .takeIf { it.isNotBlank() && it != "null" }
                val modelConfirmed = obj.optBoolean("isConfirmedPublicAnnouncement", false)
                val notes = obj.optString("verificationNotes").ifBlank {
                    "Extracted from public source"
                }

                val status = when {
                    parsedDate.isBefore(today) -> VerificationStatus.EXPIRED
                    modelConfirmed && (lawnName != null || banquetName != null || venueAddress.isNotBlank()) ->
                        VerificationStatus.CONFIRMED
                    else -> VerificationStatus.UNVERIFIED
                }

                val venueKey = lawnName ?: banquetName ?: venueAddress
                val id = GeoUtils.buildDeduplicationId(
                    venueName = venueKey,
                    weddingDate = weddingDateStr,
                    brideName = brideName,
                    groomName = groomName,
                    city = city
                )

                extracted.add(
                    WeddingEvent(
                        id = id,
                        brideName = brideName,
                        groomName = groomName,
                        weddingDate = weddingDateStr,
                        weddingTime = weddingTime,
                        marriageLawnName = lawnName,
                        banquetHallName = banquetName,
                        venueAddress = venueAddress.ifBlank { "$city, $district" },
                        city = city,
                        district = district,
                        latitude = null,
                        longitude = null,
                        coordinatesVerified = false,
                        sourceUrl = sourceUrl,
                        sourceTitle = sourceTitle,
                        sourcePublishedDate = publishedDate,
                        verificationStatus = status,
                        verificationNotes = notes
                    )
                )
            }

            return extracted to summaryNote
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Gemini extraction timed out", e)
            throw e
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini extraction failed", e)
            throw e
        }
    }

    private fun buildPrompt(
        location: LocationInfo,
        radiusKm: Int,
        customQuery: String?,
        webDocuments: List<PublicWebDocument>,
        nearbyVenues: List<PublicVenue>,
        today: LocalDate
    ): String {
        val docsBlock = webDocuments.mapIndexed { idx, doc ->
            """
            [SOURCE ${idx + 1}]
            URL: ${doc.sourceUrl}
            TITLE: ${doc.title}
            PUBLISHED_HINT: ${doc.publishedHint ?: "Unknown"}
            CONTENT: ${doc.snippet}
            """.trimIndent()
        }.joinToString("\n\n")

        val venueNames = nearbyVenues.take(15).joinToString(", ") { it.name }

        return """
            You are an AI Wedding Discovery & Verification Engine for India.
            Today's date is $today.
            Target Location: City=${location.city}, District=${location.district}, State=${location.state}, Radius=${radiusKm}km.
            Custom Search Query: ${customQuery ?: "None (general local discovery)"}
            Known Local Public Venues (from OpenStreetMap): ${venueNames.ifBlank { "None listed" }}

            STRICT ANTI-FABRICATION RULES (MANDATORY):
            1. Extract ONLY real, specific wedding events explicitly mentioned in the [SOURCE] blocks below.
            2. NEVER invent, guess, or fabricate bride names, groom names, wedding dates, wedding times, venues, or URLs.
            3. If a source is only a generic venue advertisement, directory listing, blog article, wedding planning guide, or vendor profile WITHOUT an actual specific wedding event date + wedding event announcement, DO NOT convert it into a wedding event!
            4. If brideName, groomName, or weddingTime is not explicitly written in the source, set it to null.
            5. Every returned event's sourceUrl MUST exactly match one of the provided [SOURCE] URLs.
            6. If no real specific public wedding announcements are present in the sources, return an empty "events": [] array and explain clearly in "summaryNote".
            7. Never include phone numbers or private contact details.

            [PUBLIC SOURCES TO ANALYZE]
            $docsBlock
        """.trimIndent()
    }

    companion object {
        private const val TAG = "GeminiDiscoveryEngine"
    }
}
