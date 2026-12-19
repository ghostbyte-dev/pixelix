package com.daniebeler.pfpixelix.domain.service.vernissage.model

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class VernissageConversationDtoTest {

    private val json = Json {
        ignoreUnknownKeys = true
    }

    @Test
    fun testDeserializeVernissageConversationDto() {
        val jsonString = """
            {
              "hasUnreadMessages": false,
              "id": "7714282926048807311",
              "isMuted": false,
              "lastActivityAt": "2026-12-14T12:59:15.586Z",
              "lastReadAt": "2026-12-19T10:39:14.396Z",
              "lastStatusId": "7719143523357821835",
              "participants": [
                {
                  "account": "daniebeler@vernissage.photos",
                  "activityPubProfile": "https://vernissage.photos/actors/daniebeler",
                  "avatarUrl": "https://dze8wklcbv7qo.cloudfront.net/eec1902f955a46e0b83150e51700f0da.jpg",
                  "bio": "Studying Informatics in Vienna",
                  "bioHtml": "<p>Studying Informatics in Vienna</p>",
                  "createdAt": "2025-02-10T22:40:09.750Z",
                  "followersCount": 104,
                  "followingCount": 171,
                  "headerUrl": "https://dze8wklcbv7qo.cloudfront.net/46524dfffe1b4c69a37a14f65a24e782.jpg",
                  "id": "7469923982968359406",
                  "includeProfilePageInSearchEngines": false,
                  "includePublicPostsInSearchEngines": false,
                  "isLocal": true,
                  "isSupporterFlagEnabled": false,
                  "name": "Daniel Hiebeler",
                  "photosCount": 3,
                  "statusesCount": 73,
                  "type": "person",
                  "updatedAt": "2026-12-08T15:29:25.839Z",
                  "url": "https://vernissage.photos/@daniebeler",
                  "userName": "daniebeler"
                },
                {
                  "account": "hiebeler05@vernissage.photos",
                  "activityPubProfile": "https://vernissage.photos/actors/hiebeler05",
                  "avatarUrl": "https://dze8wklcbv7qo.cloudfront.net/f0d96962eead4b9b8c7da37c05a56f37.jpg",
                  "bio": "Posting photos of nature",
                  "bioHtml": "<p>Posting photos of nature</p>",
                  "createdAt": "2026-06-03T14:31:23.752Z",
                  "followersCount": 115,
                  "followingCount": 154,
                  "headerUrl": "https://dze8wklcbv7qo.cloudfront.net/0fa19d1a0b3b46f5a0cf68ce11e3a019.jpg",
                  "id": "7647176742108400565",
                  "includeProfilePageInSearchEngines": true,
                  "includePublicPostsInSearchEngines": true,
                  "isLocal": true,
                  "isSupporterFlagEnabled": false,
                  "name": "Emanuel",
                  "photosCount": 37,
                  "publishedAt": "2026-06-03T14:31:23.751Z",
                  "statusesCount": 59,
                  "type": "person",
                  "updatedAt": "2026-12-04T19:06:42.033Z",
                  "url": "https://vernissage.photos/@hiebeler05",
                  "userName": "hiebeler05"
                }
              ],
              "summary": "hallooooooo"
            }
        """.trimIndent()

        val dto = json.decodeFromString<VernissageConversationDto>(jsonString)

        assertEquals("7714282926048807311", dto.id)
        assertFalse(dto.hasUnreadMessages)
        assertEquals(false, dto.isMuted)
        assertEquals("2026-12-14T12:59:15.586Z", dto.lastActivityAt)
        assertEquals("2026-12-19T10:39:14.396Z", dto.lastReadAt)
        assertEquals("7719143523357821835", dto.lastStatusId)
        assertEquals("hallooooooo", dto.summary)
        assertEquals(2, dto.participants.size)
        assertEquals("Daniel Hiebeler", dto.participants[0].displayname)
        assertEquals("daniebeler", dto.participants[0].username)
        assertEquals("Emanuel", dto.participants[1].displayname)
        assertEquals("hiebeler05", dto.participants[1].username)

        val domain = dto.toDomain()
        assertEquals("7714282926048807311", domain.id)
        assertFalse(domain.unread)
        assertEquals(0, domain.unreadCount)
        assertEquals("hallooooooo", domain.lastMessageText)
        assertEquals("2026-12-14T12:59:15.586Z", domain.lastActivityAt)
        assertFalse(domain.isMuted)
        assertEquals(2, domain.accounts.size)
    }
}
