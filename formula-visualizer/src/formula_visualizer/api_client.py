"""REST API client for the Java formula debug backend."""
import requests
from typing import Optional


class ApiClient:
    def __init__(self, base_url: str = "http://localhost:8080"):
        self.base_url = base_url.rstrip("/")
        self.session = requests.Session()

    def upload_workbook(self, file_path: str) -> dict:
        with open(file_path, "rb") as f:
            resp = self.session.post(
                f"{self.base_url}/api/v1/workbooks/upload",
                files={"file": f},
            )
        resp.raise_for_status()
        return resp.json()

    def get_workbook(self, workbook_id: str) -> dict:
        resp = self.session.get(f"{self.base_url}/api/v1/workbooks/{workbook_id}")
        resp.raise_for_status()
        return resp.json()

    def get_formulas(self, workbook_id: str, sheet: Optional[str] = None, min_complexity: int = 0) -> list:
        params = {"minComplexity": min_complexity}
        if sheet:
            params["sheet"] = sheet
        resp = self.session.get(
            f"{self.base_url}/api/v1/workbooks/{workbook_id}/formulas", params=params
        )
        resp.raise_for_status()
        return resp.json()

    def parse_formula(self, formula: str) -> dict:
        resp = self.session.post(
            f"{self.base_url}/api/v1/formulas/parse", json={"formula": formula}
        )
        resp.raise_for_status()
        return resp.json()

    def get_cell_ast(self, workbook_id: str, cell_ref: str) -> dict:
        resp = self.session.get(
            f"{self.base_url}/api/v1/workbooks/{workbook_id}/cells/{cell_ref}/ast"
        )
        resp.raise_for_status()
        return resp.json()

    def evaluate_step_by_step(self, workbook_id: str, cell_ref: str) -> dict:
        resp = self.session.post(
            f"{self.base_url}/api/v1/workbooks/{workbook_id}/debug/evaluate",
            json={"cellRef": cell_ref},
        )
        resp.raise_for_status()
        return resp.json()

    def get_dependency_graph(self, workbook_id: str) -> dict:
        resp = self.session.get(
            f"{self.base_url}/api/v1/workbooks/{workbook_id}/dependencies/graph"
        )
        resp.raise_for_status()
        return resp.json()

    def get_errors(self, workbook_id: str, cell_ref: str) -> list:
        resp = self.session.get(
            f"{self.base_url}/api/v1/workbooks/{workbook_id}/cells/{cell_ref}/errors"
        )
        resp.raise_for_status()
        return resp.json()

    def batch_validate(self, workbook_id: str) -> dict:
        resp = self.session.post(
            f"{self.base_url}/api/v1/workbooks/{workbook_id}/validate"
        )
        resp.raise_for_status()
        return resp.json()

    def delete_workbook(self, workbook_id: str):
        resp = self.session.delete(f"{self.base_url}/api/v1/workbooks/{workbook_id}")
        resp.raise_for_status()
