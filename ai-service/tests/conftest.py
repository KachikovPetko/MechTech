import sys
from pathlib import Path

import pytest

ROOT = Path(__file__).parent.parent
sys.path.insert(0, str(ROOT))

import train as training  # noqa: E402


@pytest.fixture(scope="session")
def trained(tmp_path_factory):
    """Истински обучени v1 и v2 във временна папка. Тестовете само ги четат."""
    artifacts = tmp_path_factory.mktemp("artifacts")
    training.train("v1", "char", ROOT / "data", artifacts)
    training.train("v2", "combined", ROOT / "data", artifacts)
    return artifacts


@pytest.fixture
def artifacts(trained, tmp_path):
    """Копие, което тестът може да поврежда."""
    import shutil
    return Path(shutil.copytree(trained, tmp_path / "artifacts"))
