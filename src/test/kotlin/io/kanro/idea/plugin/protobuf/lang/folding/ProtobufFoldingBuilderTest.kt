package io.kanro.idea.plugin.protobuf.lang.folding

import com.intellij.psi.PsiComment
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.testFramework.fixtures.BasePlatformTestCase

class ProtobufFoldingBuilderTest : BasePlatformTestCase() {
    fun testVisualStudioCustomFoldingRegion() {
        assertCustomFoldingRegion(
            "//region Messages",
            "//endregion",
            "Messages",
        )
    }

    fun testNetBeansCustomFoldingRegion() {
        assertCustomFoldingRegion(
            "// <editor-fold desc=\"Messages\">",
            "// </editor-fold>",
            "Messages",
        )
    }

    private fun assertCustomFoldingRegion(start: String, end: String, placeholder: String) {
        val file = myFixture.configureByText(
            "sample.proto",
            """
            |$start
            |syntax = "proto3";
            |
            |message Foo {
            |  string name = 1;
            |}
            |$end
            """.trimMargin(),
        )
        val builder = ProtobufFoldingBuilder()
        val descriptors = builder.buildFoldRegions(file, myFixture.editor.document, false)
        val region = descriptors.single { it.range == file.textRange }

        assertEquals(placeholder, builder.getPlaceholderText(region.element, region.range))
        assertTrue(builder.isCustomRegionStart(region.element))

        val comments = PsiTreeUtil.findChildrenOfType(file, PsiComment::class.java)
        val startComment = comments.single { it.text == start }
        val endComment = comments.single { it.text == end }
        assertFalse(descriptors.any { it.range == startComment.textRange })
        assertFalse(descriptors.any { it.range == endComment.textRange })
    }
}
