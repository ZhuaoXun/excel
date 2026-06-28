"""Calculation chain heatmap visualization."""
import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
import matplotlib.patches as mpatches
import numpy as np
from pathlib import Path
from typing import Optional


def render_heatmap(
    heatmap_data: dict,
    output_path: str = "heatmap",
    format: str = "png",
    sheet_filter: Optional[str] = None,
    title: str = "Formula Complexity Heatmap",
) -> str:
    """Render calculation chain heatmap.

    Args:
        heatmap_data: Dict mapping cell addresses (Sheet!Cell) to complexity scores
        output_path: Output file path without extension
        format: png, svg, pdf
        sheet_filter: Only show cells from this sheet
        title: Chart title

    Returns:
        Path to generated file.
    """
    # Parse cell addresses and filter
    cells = []
    for addr, score in heatmap_data.items():
        parts = addr.split("!")
        if len(parts) == 2:
            sheet, cell = parts
        else:
            sheet, cell = "Sheet1", addr

        if sheet_filter and sheet != sheet_filter:
            continue

        col, row = _parse_cell(cell)
        if col is not None and row is not None:
            cells.append({"sheet": sheet, "col": col, "row": row, "score": score, "addr": addr})

    if not cells:
        return ""

    # Determine grid dimensions
    max_col = max(c["col"] for c in cells) + 1
    max_row = max(c["row"] for c in cells) + 1

    # Cap grid size for visualization
    max_col = min(max_col, 26)
    max_row = min(max_row, 50)

    # Build heatmap grid
    grid = np.zeros((max_row, max_col))
    for c in cells:
        if c["row"] < max_row and c["col"] < max_col:
            grid[c["row"], c["col"]] = c["score"]

    # Plot
    fig, ax = plt.subplots(1, 1, figsize=(max(8, max_col * 0.6), max(6, max_row * 0.4)))

    # Normalize scores for color mapping
    max_score = max(c["score"] for c in cells) if cells else 1
    if max_score == 0:
        max_score = 1

    im = ax.imshow(
        grid,
        cmap="RdYlGn_r",
        aspect="auto",
        vmin=0,
        vmax=max_score,
        interpolation="nearest",
    )

    # Labels
    col_labels = [chr(65 + i) for i in range(max_col)]
    row_labels = [str(i + 1) for i in range(max_row)]

    ax.set_xticks(range(max_col))
    ax.set_xticklabels(col_labels, fontsize=8)
    ax.set_yticks(range(max_row))
    ax.set_yticklabels(row_labels, fontsize=8)
    ax.set_title(title, fontsize=12, fontweight="bold")
    ax.set_xlabel("Column")
    ax.set_ylabel("Row")

    # Colorbar
    cbar = plt.colorbar(im, ax=ax, shrink=0.8)
    cbar.set_label("Complexity Score", fontsize=9)

    # Annotate high-score cells
    for c in sorted(cells, key=lambda x: x["score"], reverse=True)[:10]:
        if c["row"] < max_row and c["col"] < max_col and c["score"] > 0:
            ax.text(
                c["col"], c["row"], str(c["score"]),
                ha="center", va="center", fontsize=7, color="white" if c["score"] > max_score * 0.6 else "black"
            )

    plt.tight_layout()
    output_file = str(Path(output_path).with_suffix(f".{format}"))
    plt.savefig(output_file, dpi=150, bbox_inches="tight")
    plt.close()
    return output_file


def _parse_cell(cell_ref: str):
    """Parse cell reference like 'A1' into (col_index, row_index)."""
    col_str = ""
    row_str = ""
    for ch in cell_ref:
        if ch.isalpha():
            col_str += ch
        elif ch.isdigit():
            row_str += ch

    if not col_str or not row_str:
        return None, None

    col_idx = 0
    for ch in col_str.upper():
        col_idx = col_idx * 26 + (ord(ch) - ord("A") + 1)
    col_idx -= 1

    row_idx = int(row_str) - 1
    return col_idx, row_idx
