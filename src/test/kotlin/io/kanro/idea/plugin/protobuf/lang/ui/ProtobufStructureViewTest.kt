package io.kanro.idea.plugin.protobuf.lang.ui

import com.intellij.psi.NavigatablePsiElement
import com.intellij.testFramework.fixtures.BasePlatformTestCase

class ProtobufStructureViewTest : BasePlatformTestCase() {
    fun testVisualStudioCustomRegion() {
        assertCustomRegion(
            "//region Messages",
            "//endregion",
        )
    }

    fun testNetBeansCustomRegion() {
        assertCustomRegion(
            "// <editor-fold desc=\"Messages\">",
            "// </editor-fold>",
        )
    }

    private fun assertCustomRegion(start: String, end: String) {
        val file = myFixture.configureByText(
            "sample.proto",
            """
            |$start
            |syntax = "proto3";
            |
            |message Foo {}
            |message Bar {}
            |$end
            |
            |message Baz {}
            """.trimMargin(),
        )
        val root = ProtobufStructureViewElement(file as NavigatablePsiElement)
        val children = root.children
        val region = children.filterIsInstance<ProtobufCustomRegionTreeElement>().single()

        assertEquals("Messages", region.presentation.presentableText)
        assertEquals(
            listOf("Foo", "Bar"),
            region.children.filterIsInstance<ProtobufStructureViewElement>().map { it.alphaSortKey },
        )
        assertEquals(
            listOf("Baz"),
            children.filterIsInstance<ProtobufStructureViewElement>().map { it.alphaSortKey },
        )
    }
}
