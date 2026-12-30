package com.krillion.manager

import com.krillion.manager.data.GitHubHistoryClient
import org.junit.Assert.assertEquals
import org.junit.Test

class GitHubHistoryClientTest {
    @Test
    fun parsesConventionalCommitHeaders() {
        val (k1, s1, t1) = GitHubHistoryClient.parseConventionalHeader("feat(keyboard,appmanager): circumflex first accent")
        assertEquals("feat", k1)
        assertEquals("keyboard,appmanager", s1)
        assertEquals("circumflex first accent", t1)

        val (k2, s2, t2) = GitHubHistoryClient.parseConventionalHeader("fix(maps): close keyboard first")
        assertEquals("fix", k2)
        assertEquals("maps", s2)
        assertEquals("close keyboard first", t2)

        val (k3, s3, t3) = GitHubHistoryClient.parseConventionalHeader("Update README documentation")
        assertEquals("", k3)
        assertEquals("", s3)
        assertEquals("Update README documentation", t3)
    }

    @Test
    fun parsesGitHubCommitsJsonArray() {
        val json = """
            [
              {
                "sha": "ac40ff0123456789abcdef0123456789abcdef01",
                "html_url": "https://github.com/pongitV/KrillionApps/commit/ac40ff0",
                "commit": {
                  "message": "feat(appmanager): add background tab\n\nDetailed notes line 1",
                  "author": {
                    "name": "pongitV",
                    "date": "2026-12-30T16:37:00Z"
                  }
                }
              }
            ]
        """.trimIndent()
        val parsed = GitHubHistoryClient.parseCommitsJson(json)
        assertEquals(1, parsed.size)
        val item = parsed.first()
        assertEquals("ac40ff0", item.shortSha)
        assertEquals("feat", item.changeKind)
        assertEquals("appmanager", item.scopeTag)
        assertEquals("add background tab", item.title)
        assertEquals("Detailed notes line 1", item.body)
        assertEquals("pongitV", item.authorName)
        assertEquals("2026-12-30", item.dateIso)
        assertEquals("https://github.com/pongitV/KrillionApps/commit/ac40ff0", item.htmlUrl)
    }

    @Test
    fun parsesGitHubCommitsAtomXmlFeed() {
        val xml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <feed xmlns="http://www.w3.org/2005/Atom">
              <entry>
                <id>tag:github.com,2008:Grit::Commit/a97948636e7481ce955dbc4472a3362a026e4b02</id>
                <link type="text/html" rel="alternate" href="https://github.com/pongitV/KrillionApps/commit/a979486"/>
                <title>
                  feat(cleaner,appmanager): cleaner swipe &amp; battery fix
                </title>
                <updated>2026-12-30T16:48:21Z</updated>
                <author><name>pongitV</name></author>
              </entry>
            </feed>
        """.trimIndent()
        val parsed = GitHubHistoryClient.parseCommitsAtomXml(xml)
        assertEquals(1, parsed.size)
        assertEquals("a979486", parsed[0].shortSha)
        assertEquals("feat", parsed[0].changeKind)
        assertEquals("cleaner,appmanager", parsed[0].scopeTag)
        assertEquals("cleaner swipe & battery fix", parsed[0].title)
        assertEquals("pongitV", parsed[0].authorName)
        assertEquals("2026-12-30", parsed[0].dateIso)
        assertEquals("https://github.com/pongitV/KrillionApps/commit/a979486", parsed[0].htmlUrl)
    }
}
