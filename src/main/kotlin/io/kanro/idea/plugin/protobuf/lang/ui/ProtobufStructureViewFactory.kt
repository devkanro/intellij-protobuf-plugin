package io.kanro.idea.plugin.protobuf.lang.ui

import com.intellij.icons.AllIcons
import com.intellij.ide.structureView.StructureViewBuilder
import com.intellij.ide.structureView.StructureViewModel
import com.intellij.ide.structureView.StructureViewModelBase
import com.intellij.ide.structureView.StructureViewTreeElement
import com.intellij.ide.structureView.TreeBasedStructureViewBuilder
import com.intellij.ide.util.treeView.smartTree.SortableTreeElement
import com.intellij.ide.util.treeView.smartTree.TreeElement
import com.intellij.lang.PsiStructureViewFactory
import com.intellij.lang.folding.CustomFoldingProvider
import com.intellij.navigation.ItemPresentation
import com.intellij.openapi.editor.Editor
import com.intellij.pom.Navigatable
import com.intellij.psi.NavigatablePsiElement
import com.intellij.psi.PsiComment
import com.intellij.psi.PsiFile
import io.kanro.idea.plugin.protobuf.lang.psi.feature.BodyOwner
import io.kanro.idea.plugin.protobuf.lang.psi.proto.ProtobufFile
import io.kanro.idea.plugin.protobuf.lang.psi.proto.structure.ProtobufDefinition
import io.kanro.idea.plugin.protobuf.lang.psi.proto.structure.ProtobufScopeItemContainer

class ProtobufStructureViewFactory : PsiStructureViewFactory {
    override fun getStructureViewBuilder(psiFile: PsiFile): StructureViewBuilder? {
        if (psiFile !is ProtobufFile) return null
        return object : TreeBasedStructureViewBuilder() {
            override fun createStructureViewModel(editor: Editor?): StructureViewModel {
                return ProtobufStructureViewModel(psiFile, editor)
            }
        }
    }
}

class ProtobufStructureViewModel(file: PsiFile, editor: Editor?) :
    StructureViewModelBase(file, editor, ProtobufStructureViewElement(file)),
    StructureViewModel.ElementInfoProvider,
    StructureViewModel.ExpandInfoProvider {
    override fun isAlwaysShowsPlus(element: StructureViewTreeElement?): Boolean {
        return element?.value is ProtobufFile
    }

    override fun isAlwaysLeaf(element: StructureViewTreeElement?): Boolean {
        return false
    }

    override fun isAutoExpand(element: StructureViewTreeElement): Boolean {
        return element.value is ProtobufFile
    }

    override fun isSmartExpand(): Boolean {
        return false
    }
}

class ProtobufStructureViewElement(private val element: NavigatablePsiElement) :
    StructureViewTreeElement,
    SortableTreeElement {
    override fun getPresentation(): ItemPresentation {
        return element.presentation ?: TODO()
    }

    override fun getChildren(): Array<TreeElement> {
        if (element !is ProtobufScopeItemContainer) return arrayOf()
        val children: List<StructureViewTreeElement> = element.items().mapNotNull {
            if (it is ProtobufDefinition) ProtobufStructureViewElement(it) else null
        }
        val childrenByElement = children.associateBy { it.value }
        val result = mutableListOf<TreeElement>()
        val regions = ArrayDeque<ProtobufCustomRegionTreeElement>()
        var currentChildren = result
        val container = (element as? BodyOwner)?.body() ?: element

        container.children.forEach { child ->
            if (child is PsiComment) {
                val provider = CustomFoldingProvider.getAllProviders().firstOrNull {
                    it.isCustomRegionStart(child.text) || it.isCustomRegionEnd(child.text)
                }
                when {
                    provider == null -> {}
                    provider.isCustomRegionStart(child.text) -> {
                        val region = ProtobufCustomRegionTreeElement(child, provider)
                        currentChildren += region
                        regions.addLast(region)
                        currentChildren = region.childElements
                    }

                    provider.isCustomRegionEnd(child.text) && regions.isNotEmpty() -> {
                        regions.removeLast()
                        currentChildren = regions.lastOrNull()?.childElements ?: result
                    }
                }
            } else {
                childrenByElement[child]?.let { currentChildren += it }
            }
        }
        return result.toTypedArray()
    }

    override fun navigate(requestFocus: Boolean) {
        element.navigate(requestFocus)
    }

    override fun canNavigate(): Boolean {
        return element.canNavigate()
    }

    override fun canNavigateToSource(): Boolean {
        return element.canNavigateToSource()
    }

    override fun getValue(): Any {
        return element
    }

    override fun getAlphaSortKey(): String {
        return element.name ?: ""
    }
}

internal class ProtobufCustomRegionTreeElement(
    private val startElement: PsiComment,
    private val provider: CustomFoldingProvider,
) : StructureViewTreeElement, SortableTreeElement {
    val childElements = mutableListOf<TreeElement>()

    override fun getPresentation(): ItemPresentation {
        return object : ItemPresentation {
            override fun getPresentableText(): String {
                return provider.getPlaceholderText(startElement.text)
            }

            override fun getIcon(unused: Boolean) = AllIcons.Nodes.CustomRegion
        }
    }

    override fun getChildren(): Array<TreeElement> {
        return childElements.toTypedArray()
    }

    override fun navigate(requestFocus: Boolean) {
        (startElement as? Navigatable)?.navigate(requestFocus)
    }

    override fun canNavigate(): Boolean {
        return (startElement as? Navigatable)?.canNavigate() ?: false
    }

    override fun canNavigateToSource(): Boolean {
        return canNavigate()
    }

    override fun getValue(): Any {
        return this
    }

    override fun getAlphaSortKey(): String {
        return provider.getPlaceholderText(startElement.text)
    }
}
