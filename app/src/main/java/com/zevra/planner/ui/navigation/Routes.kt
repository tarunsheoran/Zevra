package com.zevra.planner.ui.navigation

import kotlinx.serialization.Serializable

@Serializable data object HomeRoute
@Serializable data object EventsRoute
@Serializable data object CalendarRoute
@Serializable data object TeamRoute
@Serializable data object ProfileRoute
/** Also opened by links like zevra://event/wedding */
@Serializable data class EventRoute(val id: String)
@Serializable data class EditorRoute(val id: String? = null)
@Serializable data class CreatedRoute(val id: String)
@Serializable data class VendorRoute(val id: String)
@Serializable data class CompareRoute(val eventId: String, val service: String)
@Serializable data object NoticesRoute
@Serializable data object ThemeRoute
@Serializable data object NoticeSettingsRoute
@Serializable data object PrivacyRoute
@Serializable data object AccountRoute
@Serializable data object HelpRoute
@Serializable data object AboutRoute
