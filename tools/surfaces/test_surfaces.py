import copy
import pathlib
import sys
import unittest

sys.path.insert(0, str(pathlib.Path(__file__).parent))
import surfaces  # noqa: E402

GOOD = {"version": 1, "surfaces": [{"id": "home.grid", "name": "Grid", "owner": "Home", "open": ["true"], "state": "Native", "icons": "Base"}]}


class Inventory(unittest.TestCase):
    def broken(self, **change):
        inventory = copy.deepcopy(GOOD)
        inventory["surfaces"][0].update(change)
        return surfaces.problems(inventory)

    def test_the_inventory_is_well_formed(self):
        self.assertEqual(surfaces.problems(surfaces.load()), [])

    def test_a_good_surface_passes(self):
        self.assertEqual(surfaces.problems(GOOD), [])

    def test_what_is_wrong_is_found(self):
        self.assertTrue(self.broken(state="Done"))
        self.assertTrue(self.broken(icons="Lucide"))
        self.assertTrue(self.broken(id="Home grid"))
        self.assertTrue(self.broken(open=[]))
        self.assertTrue(self.broken(owned="Home"))
        self.assertTrue(self.broken(icons="Upstream"))

    def test_a_surface_is_listed_once(self):
        self.assertTrue(surfaces.problems({"version": 1, "surfaces": GOOD["surfaces"] * 2}))

    def test_the_summary_counts_each_state(self):
        self.assertEqual(surfaces.summary(GOOD), "1 Native, 0 Adapted, 0 Leak")


if __name__ == "__main__":
    unittest.main()
