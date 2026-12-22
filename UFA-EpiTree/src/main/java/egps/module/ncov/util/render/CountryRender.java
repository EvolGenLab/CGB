package egps.module.ncov.util.render;

import java.awt.Color;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Objects;

import egps.module.ncov.gui.tree.TreeOperationUtil;
import egps.module.ncov.model.entity.CountriesByContinent;
import egps.module.ncov.model.entity.Country;
import egps.module.ncov.model.tree.GraphicsNode;
import egps.module.ncov.model.tree.TreeDrawUnit;

public class CountryRender implements ColorRander {

	Map<String, Color> colorMap = new HashMap<String, Color>();

	public CountryRender(CountriesByContinent countryRender) {
		Map<String, List<Country>> map = countryRender.getContinent2countriesMap();

		for (Entry<String, List<Country>> entry : map.entrySet()) {
			List<Country> value = entry.getValue();
			for (Country country : value) {
				Color color = Color.decode(country.getCurrentColor());
				colorMap.put(country.getCountryName(), color);
			}
		}

	}

	@Override
	public void renderNodes(GraphicsNode rootNode) {
		TreeOperationUtil.recursiveIterateTreeIF(rootNode, node -> {
//
//			if (Objects.equals("CGB1542.1784", node.getCGBID())) {
//				System.out.println();
//			}
			// yudalang, Only leaves need to render
			TreeDrawUnit drawUnit = node.getDrawUnit();
			if (node.getChildCount() == 0 && !node.getCollapse()) {
				String name = node.getCountryName();
				Color color = colorMap.get(name);
				if (color == null) {
					drawUnit.setLineColor(Color.lightGray);
				} else {
					drawUnit.setLineColor(color);
				}
			} else {
				drawUnit.setLineColor(Color.lightGray);
			}

		});

	}

}
