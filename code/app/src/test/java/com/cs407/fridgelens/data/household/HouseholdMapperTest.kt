package com.cs407.fridgelens.data.household

import com.cs407.fridgelens.data.model.Household
import com.cs407.fridgelens.data.model.Member
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class HouseholdMapperTest {

    private val creator = HouseholdUser("u1", "Hriday")

    @Test
    fun newHouseholdData_listsTheCreatorAsTheOnlyMember() {
        val data = HouseholdMapper.newHouseholdData("Johnson St", "KX742P", creator)

        assertEquals("Johnson St", data["name"])
        assertEquals("KX742P", data["inviteCode"])
        assertEquals("u1", data["createdBy"])
        assertEquals(listOf("u1"), data["memberUids"])
        assertEquals(mapOf("u1" to "Hriday"), data["memberNames"])
    }

    @Test
    fun fromData_roundTripsANewHousehold() {
        val data = HouseholdMapper.newHouseholdData("Johnson St", "KX742P", creator)

        val household = HouseholdMapper.fromData("h1", data)

        assertEquals(
            Household("h1", "Johnson St", "KX742P", listOf(Member("u1", "Hriday")), createdBy = "u1"),
            household
        )
    }

    @Test
    fun fromData_keepsMemberOrderAndBlanksAMissingName() {
        val data = mapOf(
            "name" to "Flat",
            "inviteCode" to "ABCDEF",
            "memberUids" to listOf("u2", "u1"),
            "memberNames" to mapOf("u1" to "Hriday")
        )

        val members = HouseholdMapper.fromData("h1", data)!!.members

        assertEquals(listOf(Member("u2", ""), Member("u1", "Hriday")), members)
    }

    @Test
    fun fromData_returnsNullWithoutANameOrCode() {
        assertNull(HouseholdMapper.fromData("h1", mapOf("inviteCode" to "ABCDEF")))
        assertNull(HouseholdMapper.fromData("h1", mapOf("name" to "Flat")))
    }

    @Test
    fun withMember_addsANewMemberOnce() {
        val household = Household("h1", "Flat", "ABCDEF", listOf(Member("u2", "Tejal")))
        val me = HouseholdUser("u1", "Hriday")

        val joined = HouseholdMapper.withMember(household, me)

        assertEquals(listOf(Member("u2", "Tejal"), Member("u1", "Hriday")), joined.members)
        assertSame(joined, HouseholdMapper.withMember(joined, me))
    }
}
