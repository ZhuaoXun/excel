"""AST tree visualization with collapse strategy and text truncation."""
from pathlib import Path
from typing import Optional


NODE_STYLES = {
    "FunctionCall": {"shape": "box", "color": "#4A90D9", "style": "filled"},
    "BinaryOp": {"shape": "ellipse", "color": "#50C878", "style": "filled"},
    "UnaryOp": {"shape": "ellipse", "color": "#50C878", "style": "filled"},
    "CellRef": {"shape": "box", "color": "#CCCCCC", "style": "filled,rounded"},
    "Range": {"shape": "box", "color": "#CCCCCC", "style": "filled,rounded"},
    "SheetRef": {"shape": "box", "color": "#FFB347", "style": "filled,rounded"},
    "Literal": {"shape": "parallelogram", "color": "#FFFACD", "style": "filled"},
    "Lambda": {"shape": "hexagon", "color": "#DDA0DD", "style": "filled"},
    "Let": {"shape": "hexagon", "color": "#DDA0DD", "style": "filled"},
    "NameRef": {"shape": "box", "color": "#E8E8E8", "style": "filled,rounded"},
    "Error": {"shape": "box", "color": "#FF6B6B", "style": "filled"},
    "Collapsed": {"shape": "box", "color": "#F0E68C", "style": "filled,dashed"},
}

# Default configuration for collapse and truncation
DEFAULT_MAX_DEPTH = 6
DEFAULT_MAX_LABEL_LENGTH = 28
DEFAULT_MAX_CHILDREN_DISPLAY = 8
COLLAPSE_PLACEHOLDER = "..."


def render_ast(
    ast_data: dict,
    output_path: str = "ast_tree",
    format: str = "svg",
    highlight_node: Optional[str] = None,
    max_depth: int = DEFAULT_MAX_DEPTH,
    max_label_length: int = DEFAULT_MAX_LABEL_LENGTH,
    max_children: int = DEFAULT_MAX_CHILDREN_DISPLAY,
    collapse_leaves: bool = True,
) -> str:
    """Render AST tree visualization with collapse and truncation support.

    Args:
        ast_data: AST JSON from the API (recursive node structure)
        output_path: Output file path (without extension)
        format: Output format (svg, png, pdf)
        highlight_node: nodeId to highlight (for step debugging)
        max_depth: Maximum tree depth before collapsing subtrees
        max_label_length: Maximum characters for node labels before truncation
        max_children: Maximum children to display per node before collapsing
        collapse_leaves: If True, merge consecutive leaf siblings into one node

    Returns:
        Path to generated file.
    """
    config = CollapseConfig(
        max_depth=max_depth,
        max_label_length=max_label_length,
        max_children=max_children,
        collapse_leaves=collapse_leaves,
    )

    dot_lines = ["digraph AST {"]
    dot_lines.append('    rankdir=TB;')
    dot_lines.append('    node [fontname="Consolas", fontsize=9];')
    dot_lines.append('    edge [fontname="Arial", fontsize=8, color="#666666"];')

    _build_dot_nodes(ast_data, dot_lines, highlight_node, config, depth=0)

    dot_lines.append("}")
    dot_content = "\n".join(dot_lines)

    dot_path = Path(output_path).with_suffix(".dot")
    dot_path.write_text(dot_content, encoding="utf-8")

    output_file = str(Path(output_path).with_suffix(f".{format}"))
    try:
        import graphviz
        src = graphviz.Source(dot_content)
        src.render(output_path, format=format, cleanup=True)
    except ImportError:
        pass

    return output_file


class CollapseConfig:
    def __init__(self, max_depth: int, max_label_length: int, max_children: int, collapse_leaves: bool):
        self.max_depth = max_depth
        self.max_label_length = max_label_length
        self.max_children = max_children
        self.collapse_leaves = collapse_leaves


def _truncate_label(label: str, max_len: int) -> str:
    """Truncate label text with ellipsis if exceeding max length."""
    if len(label) <= max_len:
        return label
    half = (max_len - 3) // 2
    return label[:half] + "..." + label[-half:]


def _count_subtree_nodes(node: dict) -> int:
    """Count total nodes in a subtree (for collapse decision)."""
    count = 1
    children = _get_children(node)
    for child in children:
        count += _count_subtree_nodes(child)
    return count


def _get_children(node: dict) -> list:
    """Extract child nodes from an AST node dict."""
    node_type = node.get("type", "")
    children = []
    if node_type == "FunctionCall":
        children = node.get("arguments", [])
    elif node_type == "BinaryOp":
        if "left" in node:
            children.append(node["left"])
        if "right" in node:
            children.append(node["right"])
    elif node_type == "UnaryOp":
        if "operand" in node:
            children.append(node["operand"])
    elif node_type == "SheetRef":
        if "reference" in node:
            children.append(node["reference"])
    elif node_type == "Lambda":
        if "body" in node:
            children.append(node["body"])
    elif node_type == "Let":
        for binding in node.get("bindings", []):
            if "value" in binding:
                children.append(binding["value"])
        if "body" in node:
            children.append(node["body"])
    elif node_type == "Range":
        if "start" in node:
            children.append(node["start"])
        if "end" in node:
            children.append(node["end"])
    return children


def _is_leaf(node: dict) -> bool:
    """Check if node is a leaf (no children)."""
    return len(_get_children(node)) == 0


def _build_dot_nodes(
    node: dict,
    lines: list,
    highlight_node: Optional[str],
    config: CollapseConfig,
    depth: int,
    parent_id: Optional[str] = None,
    edge_label: str = "",
):
    """Recursively build DOT nodes with collapse/truncation strategies."""
    node_type = node.get("type", "Unknown")
    node_id = node.get("nodeId", "unknown")

    # --- Collapse Strategy: depth limit ---
    if depth >= config.max_depth and not _is_leaf(node):
        subtree_count = _count_subtree_nodes(node)
        collapsed_label = f"[{node_type}: {subtree_count} nodes]"
        collapsed_label = _truncate_label(collapsed_label, config.max_label_length)
        style_info = NODE_STYLES["Collapsed"]
        lines.append(
            f'    "{node_id}" [label="{_escape(collapsed_label)}", shape={style_info["shape"]}, '
            f'fillcolor="{style_info["color"]}80", style="{style_info["style"]}", '
            f'color="#999999", penwidth=1, tooltip="{_escape(node.get("formula", ""))}"];'
        )
        if parent_id:
            lbl = f' [label="{edge_label}"]' if edge_label else ""
            lines.append(f'    "{parent_id}" -> "{node_id}"{lbl};')
        return

    # Build label with truncation
    label = _get_node_label(node)
    label = _truncate_label(label, config.max_label_length)

    # Get style
    style_info = NODE_STYLES.get(node_type, {"shape": "box", "color": "#FFFFFF", "style": "filled"})
    penwidth = "3" if node_id == highlight_node else "1"
    border_color = "#FF0000" if node_id == highlight_node else "#333333"

    # Add tooltip for truncated nodes showing full formula
    formula = node.get("formula", "")
    tooltip_attr = ""
    if len(formula) > config.max_label_length:
        tooltip_attr = f', tooltip="{_escape(formula)}"'

    lines.append(
        f'    "{node_id}" [label="{_escape(label)}", shape={style_info["shape"]}, '
        f'fillcolor="{style_info["color"]}80", style="{style_info["style"]}", '
        f'color="{border_color}", penwidth={penwidth}{tooltip_attr}];'
    )

    if parent_id:
        lbl = f' [label="{edge_label}"]' if edge_label else ""
        lines.append(f'    "{parent_id}" -> "{node_id}"{lbl};')

    # Process children with collapse strategies
    children = _get_child_entries(node)

    if not children:
        return

    # --- Collapse Strategy: too many children ---
    if len(children) > config.max_children:
        # Show first N-1 children and a summary node for the rest
        shown = children[: config.max_children - 1]
        hidden_count = len(children) - (config.max_children - 1)

        for child_node, child_label in shown:
            _build_dot_nodes(child_node, lines, highlight_node, config, depth + 1, node_id, child_label)

        # Collapsed summary for remaining children
        collapsed_id = f"{node_id}_collapsed"
        summary_label = f"[+{hidden_count} more]"
        style_info_c = NODE_STYLES["Collapsed"]
        lines.append(
            f'    "{collapsed_id}" [label="{summary_label}", shape={style_info_c["shape"]}, '
            f'fillcolor="{style_info_c["color"]}80", style="{style_info_c["style"]}", color="#999999"];'
        )
        lines.append(f'    "{node_id}" -> "{collapsed_id}" [style=dashed, color="#999999"];')
        return

    # --- Collapse Strategy: merge consecutive leaf siblings ---
    if config.collapse_leaves and len(children) > 3:
        leaf_run = []
        for child_node, child_label in children:
            if _is_leaf(child_node):
                leaf_run.append((child_node, child_label))
            else:
                # Flush any accumulated leaf run
                _flush_leaf_run(leaf_run, lines, highlight_node, config, depth, node_id)
                leaf_run = []
                _build_dot_nodes(child_node, lines, highlight_node, config, depth + 1, node_id, child_label)

        _flush_leaf_run(leaf_run, lines, highlight_node, config, depth, node_id)
    else:
        for child_node, child_label in children:
            _build_dot_nodes(child_node, lines, highlight_node, config, depth + 1, node_id, child_label)


def _flush_leaf_run(
    leaf_run: list,
    lines: list,
    highlight_node: Optional[str],
    config: CollapseConfig,
    depth: int,
    parent_id: str,
):
    """Merge consecutive leaf nodes into a compact representation if there are many."""
    if not leaf_run:
        return

    if len(leaf_run) <= 3:
        # Not enough to collapse — render normally
        for child_node, child_label in leaf_run:
            _build_dot_nodes(child_node, lines, highlight_node, config, depth + 1, parent_id, child_label)
    else:
        # Merge into a single summary node
        labels = [_truncate_label(_get_node_label(n), 12) for n, _ in leaf_run]
        merged_label = ", ".join(labels[:4])
        if len(labels) > 4:
            merged_label += f" +{len(labels)-4}"
        merged_label = _truncate_label(merged_label, config.max_label_length)

        merged_id = f"{leaf_run[0][0].get('nodeId', 'x')}_merged"
        style_info = NODE_STYLES.get("CellRef", NODE_STYLES["Collapsed"])
        lines.append(
            f'    "{merged_id}" [label="{_escape(merged_label)}", shape=record, '
            f'fillcolor="{style_info["color"]}60", style="filled,rounded", color="#666666"];'
        )
        lines.append(f'    "{parent_id}" -> "{merged_id}" [label="{len(leaf_run)} refs"];')


def _get_child_entries(node: dict) -> list:
    """Get children as (node_dict, edge_label) tuples."""
    node_type = node.get("type", "")
    entries = []

    if node_type == "FunctionCall":
        for i, arg in enumerate(node.get("arguments", [])):
            entries.append((arg, f"arg{i+1}"))
    elif node_type == "BinaryOp":
        if "left" in node:
            entries.append((node["left"], "L"))
        if "right" in node:
            entries.append((node["right"], "R"))
    elif node_type == "UnaryOp":
        if "operand" in node:
            entries.append((node["operand"], ""))
    elif node_type == "SheetRef":
        if "reference" in node:
            entries.append((node["reference"], "ref"))
    elif node_type == "Lambda":
        if "body" in node:
            entries.append((node["body"], "body"))
    elif node_type == "Let":
        for binding in node.get("bindings", []):
            if "value" in binding:
                entries.append((binding["value"], binding.get("name", "")))
        if "body" in node:
            entries.append((node["body"], "body"))
    elif node_type == "Range":
        if "start" in node:
            entries.append((node["start"], "start"))
        if "end" in node:
            entries.append((node["end"], "end"))

    return entries


def _get_node_label(node: dict) -> str:
    """Get display label for a node."""
    node_type = node.get("type", "Unknown")
    if node_type == "FunctionCall":
        name = node.get("functionName", "?")
        argc = len(node.get("arguments", []))
        return f"{name}({argc})"
    elif node_type == "BinaryOp":
        return node.get("operator", "?")
    elif node_type == "UnaryOp":
        return node.get("operator", "?")
    elif node_type == "CellRef":
        return node.get("formula", "?")
    elif node_type == "Range":
        return node.get("formula", "?")
    elif node_type == "SheetRef":
        return node.get("sheetName", "?") + "!"
    elif node_type == "Literal":
        val = str(node.get("value", "?"))
        return val
    elif node_type == "Lambda":
        params = node.get("parameters", [])
        return "LAMBDA(" + ",".join(params) + ")"
    elif node_type == "Let":
        bindings = node.get("bindings", [])
        names = [b.get("name", "?") for b in bindings]
        return "LET(" + ",".join(names) + ")"
    elif node_type == "NameRef":
        return node.get("name", "?")
    elif node_type == "Error":
        return "ERROR"
    return node_type


def _escape(s: str) -> str:
    """Escape text for DOT format."""
    return s.replace("\\", "\\\\").replace('"', '\\"').replace("\n", "\\n").replace("<", "\\<").replace(">", "\\>")
