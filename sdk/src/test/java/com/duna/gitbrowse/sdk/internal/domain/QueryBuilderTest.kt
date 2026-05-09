package com.duna.gitbrowse.sdk.internal.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class QueryBuilderTest {

    @Test
    fun `GIVEN null language WHEN build THEN uses default kotlin and stars filter`() {
        val q = QueryBuilder.build(language = null)
        assertThat(q).isEqualTo("language:kotlin stars:>0")
    }

    @Test
    fun `GIVEN blank language WHEN build THEN uses default kotlin and stars filter`() {
        val q = QueryBuilder.build(language = "   ")
        assertThat(q).isEqualTo("language:kotlin stars:>0")
    }

    @Test
    fun `GIVEN explicit language WHEN build THEN narrows to that language`() {
        val q = QueryBuilder.build(language = "rust")
        assertThat(q).isEqualTo("language:rust stars:>0")
    }

    @Test
    fun `GIVEN language with surrounding whitespace WHEN build THEN trims it`() {
        val q = QueryBuilder.build(language = "  Swift  ")
        assertThat(q).isEqualTo("language:Swift stars:>0")
    }
}
