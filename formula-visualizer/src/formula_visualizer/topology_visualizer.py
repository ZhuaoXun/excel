"""Dependency topology graph visualization using NetworkX and Graphviz."""
import networkx as nx
from pathlib import Path
from typing import Optional


# Color palette for different sheets
SHEET_COLORS = [
    "#4A90D9", "#50C878", "#FFB347", "#FF6B6B", "#9B59B6",
    "#1ABC9C", "#F39C12", "#E74C3C", "#3498DB", "#2ECC71",
]


def build_graph(graph_data: dict) -> nx.DiGraph:
    """Build NetworkX directed graph from API response."""
    G = nx.DiGraph()

    for node in graph_data.get("nodes", []):
        G.add_node(
            node["id"],
            sheet=node["sheet"],
            cell=node["cell"],
        )

    for edge in graph_data.get("edges", []):
        G.add_edge(
            edge["source"],
            edge["target"],
            cross_sheet=edge.get("crossSheet", False),
            ref_type=edge.get("type", "direct"),
        )

    return G


def render_topology(
    graph_data: dict,
    output_path: str = "topology_graph",
    format: str = "svg",
    highlight_cell: Optional[str] = None,
    error_cells: Optional[list] = None,
) -> str:
    """Render dependency topology graph to file.

    Returns path to the generated file.
    """
    G = build_graph(graph_data)
    if G.number_of_nodes() == 0:
        return ""

    # Assign colors by sheet
    sheets = sorted(set(nx.get_node_attributes(G, "sheet").values()))
    sheet_color_map = {s: SHEET_COLORS[i % len(SHEET_COLORS)] for i, s in enumerate(sheets)}

    error_set = set(error_cells or [])

    # Build DOT representation
    dot_lines = ["digraph DependencyGraph {"]
    dot_lines.append('    rankdir=LR;')
    dot_lines.append('    node [shape=box, style="rounded,filled", fontname="Arial", fontsize=10];')
    dot_lines.append('    edge [fontname="Arial", fontsize=8];')

    # Group nodes by sheet (subgraphs)
    for sheet in sheets:
        dot_lines.append(f'    subgraph "cluster_{sheet}" {{')
        dot_lines.append(f'        label="{sheet}";')
        dot_lines.append(f'        style=dashed;')
        dot_lines.append(f'        color="{sheet_color_map[sheet]}";')

        for node_id, data in G.nodes(data=True):
            if data.get("sheet") == sheet:
                color = sheet_color_map[sheet]
                border_color = "red" if node_id in error_set else "#333333"
                penwidth = "3" if node_id == highlight_cell else "1"
                cell_label = data.get("cell", node_id)
                dot_lines.append(
                    f'        "{node_id}" [label="{cell_label}", fillcolor="{color}40", '
                    f'color="{border_color}", penwidth={penwidth}];'
                )
        dot_lines.append("    }")

    # Edges
    for src, dst, data in G.edges(data=True):
        cross_sheet = data.get("cross_sheet", False)
        style = "dashed" if cross_sheet else "solid"
        color = "#999999" if cross_sheet else "#333333"
        label = ""
        if cross_sheet:
            dst_sheet = G.nodes[dst].get("sheet", "")
            label = f' [label="{dst_sheet}"]'
        dot_lines.append(
            f'    "{src}" -> "{dst}" [style={style}, color="{color}"{label}];'
        )

    dot_lines.append("}")
    dot_content = "\n".join(dot_lines)

    # Write DOT file
    dot_path = Path(output_path).with_suffix(".dot")
    dot_path.write_text(dot_content, encoding="utf-8")

    # Try to render with graphviz
    output_file = str(Path(output_path).with_suffix(f".{format}"))
    try:
        import graphviz
        src = graphviz.Source(dot_content)
        src.render(output_path, format=format, cleanup=True)
    except ImportError:
        pass

    return output_file


def get_precedent_subgraph(graph_data: dict, cell: str, depth: int = 3) -> dict:
    """Extract subgraph showing only precedents of a cell up to given depth."""
    G = build_graph(graph_data)
    if cell not in G:
        return {"nodes": [], "edges": []}

    # BFS to find predecessors
    visited = set()
    queue = [(cell, 0)]
    visited.add(cell)

    while queue:
        current, d = queue.pop(0)
        if d >= depth:
            continue
        for successor in G.successors(current):
            if successor not in visited:
                visited.add(successor)
                queue.append((successor, d + 1))

    subgraph = G.subgraph(visited)
    nodes = [{"id": n, "sheet": subgraph.nodes[n].get("sheet", ""), "cell": subgraph.nodes[n].get("cell", "")} for n in subgraph.nodes]
    edges = [{"source": u, "target": v, "crossSheet": subgraph.edges[u, v].get("cross_sheet", False), "type": subgraph.edges[u, v].get("ref_type", "direct")} for u, v in subgraph.edges]

    return {"nodes": nodes, "edges": edges}
