"""Flask web UI for interactive formula debugging."""
from flask import Flask, render_template_string, request, jsonify, send_file
from pathlib import Path
import json
import sys
import os

from .api_client import ApiClient
from .topology_visualizer import render_topology, get_precedent_subgraph
from .ast_visualizer import render_ast
from .heatmap_generator import render_heatmap
from .report_exporter import generate_report

app = Flask(__name__)
client = ApiClient()

HTML_INDEX = """<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <title>Excel Formula Debug Tool</title>
    <style>
        * { box-sizing: border-box; margin: 0; padding: 0; }
        body { font-family: 'Segoe UI', sans-serif; background: #f5f7fa; color: #333; }
        .header { background: #2c3e50; color: white; padding: 15px 30px; }
        .header h1 { font-size: 1.4em; }
        .container { max-width: 1400px; margin: 20px auto; padding: 0 20px; }
        .card { background: white; border-radius: 8px; box-shadow: 0 2px 8px rgba(0,0,0,0.1); padding: 20px; margin-bottom: 20px; }
        .card h2 { color: #2980b9; margin-bottom: 15px; font-size: 1.2em; }
        .grid { display: grid; grid-template-columns: 1fr 1fr; gap: 20px; }
        input[type="file"], input[type="text"], select { padding: 8px 12px; border: 1px solid #ddd; border-radius: 4px; width: 100%; }
        button { background: #3498db; color: white; border: none; padding: 10px 20px; border-radius: 4px; cursor: pointer; }
        button:hover { background: #2980b9; }
        .btn-danger { background: #e74c3c; }
        .formula-list { max-height: 400px; overflow-y: auto; }
        .formula-item { padding: 8px; border-bottom: 1px solid #eee; cursor: pointer; font-family: monospace; font-size: 0.85em; }
        .formula-item:hover { background: #ecf0f1; }
        .formula-item .cell { font-weight: bold; color: #2980b9; }
        .formula-item .score { float: right; background: #eee; padding: 2px 6px; border-radius: 3px; font-size: 0.8em; }
        .formula-item.circular-highlight { background: #fdecea; border-left: 3px solid #e74c3c; }
        .cycle-path { background: #fdf2f2; border: 1px solid #f5c6cb; border-radius: 6px; padding: 12px; margin: 8px 0; }
        .cycle-path .path-arrow { color: #e74c3c; font-weight: bold; font-family: monospace; }
        .cycle-path .cycle-node { display: inline-block; background: #e74c3c; color: white; padding: 2px 8px; border-radius: 3px; margin: 2px; font-family: monospace; font-size: 0.85em; }
        .cycle-path .cycle-header { font-weight: bold; color: #c0392b; margin-bottom: 6px; }
        .step-list { max-height: 500px; overflow-y: auto; }
        .step { padding: 6px 10px; border-left: 3px solid #ddd; margin: 4px 0; font-family: monospace; font-size: 0.85em; }
        .step .expr { color: #2c3e50; }
        .step .result { color: #27ae60; font-weight: bold; }
        .step .error { color: #e74c3c; }
        .error-item { padding: 8px; margin: 4px 0; border-radius: 4px; }
        .error-item.ERROR { background: #fdecea; border-left: 3px solid #e74c3c; }
        .error-item.WARNING { background: #fef9e7; border-left: 3px solid #f39c12; }
        .error-item.INFO { background: #eaf2f8; border-left: 3px solid #3498db; }
        #ast-image, #topology-image { max-width: 100%; overflow: auto; }
        .tabs { display: flex; border-bottom: 2px solid #ddd; margin-bottom: 15px; }
        .tab { padding: 8px 16px; cursor: pointer; border-bottom: 2px solid transparent; margin-bottom: -2px; }
        .tab.active { border-bottom-color: #3498db; color: #3498db; font-weight: bold; }
        .hidden { display: none; }
    </style>
</head>
<body>
    <div class="header"><h1>Excel Formula Visualization & Debug Tool</h1></div>
    <div class="container">
        <div class="card">
            <h2>Upload Workbook</h2>
            <form id="upload-form" enctype="multipart/form-data">
                <input type="file" id="file-input" accept=".xlsx,.xls">
                <button type="submit" style="margin-top:10px;">Upload & Analyze</button>
            </form>
            <div id="upload-status" style="margin-top:10px;"></div>
        </div>

        <div class="card">
            <h2>Quick Formula Parse</h2>
            <input type="text" id="formula-input" placeholder="Enter formula (e.g., =IF(A1>0, INDEX(B:B, MATCH(A1,A:A,0)), 0))">
            <button onclick="parseFormula()" style="margin-top:10px;">Parse & Visualize</button>
        </div>

        <div class="grid">
            <div class="card">
                <h2>Formulas</h2>
                <select id="sheet-filter"><option value="">All Sheets</option></select>
                <div class="formula-list" id="formula-list"></div>
            </div>
            <div class="card">
                <h2>AST Tree</h2>
                <div id="ast-image"></div>
            </div>
        </div>

        <div class="grid">
            <div class="card">
                <h2>Step-by-Step Evaluation</h2>
                <div class="step-list" id="step-list"></div>
            </div>
            <div class="card">
                <h2>Error Analysis</h2>
                <div id="error-list"></div>
            </div>
        </div>

        <div class="card">
            <h2>Dependency Topology</h2>
            <div id="topology-image"></div>
        </div>

        <div class="card">
            <h2>Circular Reference Detection</h2>
            <button onclick="detectCircular()">Detect Circular References</button>
            <div id="circular-results" style="margin-top:10px;"></div>
        </div>

        <div class="card">
            <h2>Actions</h2>
            <button onclick="batchValidate()">Batch Validate</button>
            <button onclick="generateHeatmap()">Generate Heatmap</button>
            <button onclick="exportReport()">Export Report</button>
        </div>
    </div>

    <script>
        let workbookId = null;
        const API = '';

        document.getElementById('upload-form').addEventListener('submit', async (e) => {
            e.preventDefault();
            const file = document.getElementById('file-input').files[0];
            if (!file) return;
            const form = new FormData();
            form.append('file', file);
            const resp = await fetch(API + '/api/upload', {method: 'POST', body: form});
            const data = await resp.json();
            workbookId = data.id;
            document.getElementById('upload-status').textContent =
                `Loaded: ${data.formulaCount} formulas across ${data.sheets} sheets`;
            loadFormulas();
        });

        async function loadFormulas() {
            if (!workbookId) return;
            const resp = await fetch(API + `/api/workbooks/${workbookId}/formulas`);
            const formulas = await resp.json();
            const list = document.getElementById('formula-list');
            list.innerHTML = formulas.map(f =>
                `<div class="formula-item" onclick="selectFormula('${f.fullAddress}')">
                    <span class="cell">${f.fullAddress}</span>
                    <span class="score">${f.complexity}</span>
                    <br>${f.formula}
                </div>`
            ).join('');
        }

        async function selectFormula(cellRef) {
            if (!workbookId) return;
            // Load AST
            const astResp = await fetch(API + `/api/workbooks/${workbookId}/cells/${cellRef}/ast`);
            const astData = await astResp.json();
            document.getElementById('ast-image').innerHTML = '<pre>' + JSON.stringify(astData.ast, null, 2) + '</pre>';

            // Load evaluation steps
            const evalResp = await fetch(API + `/api/workbooks/${workbookId}/debug/evaluate`, {
                method: 'POST', headers: {'Content-Type':'application/json'},
                body: JSON.stringify({cellRef})
            });
            const evalData = await evalResp.json();
            const stepList = document.getElementById('step-list');
            stepList.innerHTML = evalData.steps.map(s => {
                const cls = s.result && s.result.startsWith('#') ? 'error' : 'result';
                return `<div class="step" style="margin-left:${s.depth*15}px">
                    <span class="expr">${s.expression}</span> = <span class="${cls}">${s.result}</span>
                </div>`;
            }).join('');

            // Load errors
            const errResp = await fetch(API + `/api/workbooks/${workbookId}/cells/${cellRef}/errors`);
            const errors = await errResp.json();
            document.getElementById('error-list').innerHTML = errors.map(e =>
                `<div class="error-item ${e.severity}">
                    <strong>[${e.ruleId}]</strong> ${e.message}<br>
                    <em>${e.suggestion}</em>
                </div>`
            ).join('') || '<p>No errors found.</p>';
        }

        async function parseFormula() {
            const formula = document.getElementById('formula-input').value;
            if (!formula) return;
            const resp = await fetch(API + '/api/formulas/parse', {
                method: 'POST', headers: {'Content-Type':'application/json'},
                body: JSON.stringify({formula})
            });
            const data = await resp.json();
            document.getElementById('ast-image').innerHTML = '<pre>' + JSON.stringify(data.ast, null, 2) + '</pre>';
        }

        async function batchValidate() {
            if (!workbookId) return alert('Upload a workbook first');
            const resp = await fetch(API + `/api/workbooks/${workbookId}/validate`, {method:'POST'});
            const data = await resp.json();
            alert(`Validation complete: ${data.errorCount} errors, ${data.warningCount} warnings, ${data.infoCount} info`);
        }

        async function generateHeatmap() {
            if (!workbookId) return alert('Upload a workbook first');
            window.open(API + `/api/workbooks/${workbookId}/heatmap?format=png`);
        }

        async function exportReport() {
            if (!workbookId) return alert('Upload a workbook first');
            window.open(API + `/api/workbooks/${workbookId}/report`);
        }

        async function detectCircular() {
            if (!workbookId) return alert('Upload a workbook first');
            const resp = await fetch(API + `/api/workbooks/${workbookId}/circular`);
            const data = await resp.json();
            const container = document.getElementById('circular-results');

            if (!data.hasCycles) {
                container.innerHTML = '<p style="color:#27ae60;font-weight:bold;">No circular references detected.</p>';
                // Remove all highlights
                document.querySelectorAll('.formula-item.circular-highlight').forEach(el => el.classList.remove('circular-highlight'));
                return;
            }

            let html = `<p style="color:#e74c3c;font-weight:bold;">Found ${data.cycleCount} circular reference(s):</p>`;
            data.cycles.forEach((cycle, idx) => {
                html += `<div class="cycle-path">`;
                html += `<div class="cycle-header">Cycle ${idx + 1} (${cycle.length} edges):</div>`;
                html += `<div>`;
                cycle.path.forEach((cell, i) => {
                    html += `<span class="cycle-node">${cell}</span>`;
                    if (i < cycle.path.length - 1) html += `<span class="path-arrow"> → </span>`;
                });
                html += `</div></div>`;
            });
            container.innerHTML = html;

            // Highlight involved cells in the formula list
            const highlightSet = new Set(data.highlightCells || []);
            document.querySelectorAll('.formula-item').forEach(el => {
                const cellAddr = el.querySelector('.cell')?.textContent;
                if (highlightSet.has(cellAddr)) {
                    el.classList.add('circular-highlight');
                } else {
                    el.classList.remove('circular-highlight');
                }
            });
        }
    </script>
</body>
</html>"""


@app.route("/")
def index():
    return render_template_string(HTML_INDEX)


@app.route("/api/upload", methods=["POST"])
def upload():
    if "file" not in request.files:
        return jsonify({"error": "No file provided"}), 400
    file = request.files["file"]
    temp_path = Path("/tmp") / file.filename
    file.save(str(temp_path))
    try:
        result = client.upload_workbook(str(temp_path))
        return jsonify(result)
    except Exception as e:
        return jsonify({"error": str(e)}), 500


@app.route("/api/workbooks/<wid>/formulas")
def get_formulas(wid):
    sheet = request.args.get("sheet")
    min_c = int(request.args.get("minComplexity", 0))
    return jsonify(client.get_formulas(wid, sheet, min_c))


@app.route("/api/workbooks/<wid>/cells/<cell_ref>/ast")
def get_ast(wid, cell_ref):
    return jsonify(client.get_cell_ast(wid, cell_ref))


@app.route("/api/workbooks/<wid>/debug/evaluate", methods=["POST"])
def evaluate(wid):
    data = request.get_json()
    return jsonify(client.evaluate_step_by_step(wid, data["cellRef"]))


@app.route("/api/workbooks/<wid>/cells/<cell_ref>/errors")
def get_errors(wid, cell_ref):
    return jsonify(client.get_errors(wid, cell_ref))


@app.route("/api/workbooks/<wid>/validate", methods=["POST"])
def validate(wid):
    return jsonify(client.batch_validate(wid))


@app.route("/api/workbooks/<wid>/circular")
def circular_refs(wid):
    """Get circular reference detection results with cycle paths."""
    resp = client.session.get(f"{client.base_url}/api/v1/workbooks/{wid}/dependencies/circular")
    resp.raise_for_status()
    return jsonify(resp.json())


@app.route("/api/workbooks/<wid>/heatmap")
def heatmap(wid):
    validation = client.batch_validate(wid)
    heatmap_data = validation.get("heatmapData", {})
    fmt = request.args.get("format", "png")
    output = render_heatmap(heatmap_data, "/tmp/heatmap", fmt)
    if output and Path(output).exists():
        return send_file(output)
    return jsonify({"error": "Failed to generate heatmap"}), 500


@app.route("/api/workbooks/<wid>/report")
def report(wid):
    validation = client.batch_validate(wid)
    output = generate_report(validation, "/tmp/report", "html")
    if output and Path(output).exists():
        return send_file(output)
    return jsonify({"error": "Failed to generate report"}), 500


@app.route("/api/formulas/parse", methods=["POST"])
def parse_formula():
    data = request.get_json()
    return jsonify(client.parse_formula(data["formula"]))


def main():
    import argparse
    parser = argparse.ArgumentParser(description="Formula Visualizer Web UI")
    parser.add_argument("--api-url", default="http://localhost:8080", help="Java backend API URL")
    parser.add_argument("--port", type=int, default=5000, help="Web UI port")
    parser.add_argument("--host", default="0.0.0.0", help="Host to bind")
    args = parser.parse_args()

    global client
    client = ApiClient(args.api_url)

    print(f"Starting Formula Visualizer on http://localhost:{args.port}")
    print(f"Backend API: {args.api_url}")
    app.run(host=args.host, port=args.port, debug=True)


if __name__ == "__main__":
    main()
