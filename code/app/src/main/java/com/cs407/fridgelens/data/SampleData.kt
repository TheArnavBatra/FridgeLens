package com.cs407.fridgelens.data

import com.cs407.fridgelens.data.model.ActivityAction
import com.cs407.fridgelens.data.model.ActivityEvent
import com.cs407.fridgelens.data.model.Household
import com.cs407.fridgelens.data.model.Member

/** Made-up data for Compose previews. The running app reads Room and Firestore only. */
object SampleData {
    fun household(): Household = Household(
        id = "sample-household",
        name = "Johnson St Apartment",
        inviteCode = "KX742P",
        members = listOf(
            Member("u1", "You"),
            Member("u2", "Tejal"),
            Member("u3", "Arnav"),
            Member("u4", "Aryan")
        )
    )

    fun activity(): List<ActivityEvent> {
        val now = System.currentTimeMillis()
        return listOf(
            ActivityEvent("e1", "sample-household", "u1", "You", ActivityAction.USED, "i1", "Oat milk", now - 2 * 60_000),
            ActivityEvent("e2", "sample-household", "u3", "Arnav", ActivityAction.ADDED, "i2", "Strawberries", now - 3 * 3_600_000),
            ActivityEvent("e3", "sample-household", "u2", "Tejal", ActivityAction.DISCARDED, "i3", "Leftover pasta", now - 26 * 3_600_000)
        )
    }
}
