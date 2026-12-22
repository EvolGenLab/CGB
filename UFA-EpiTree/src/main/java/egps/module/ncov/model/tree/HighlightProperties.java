package egps.module.ncov.model.tree;

import java.awt.Color;
import java.util.HashMap;
import java.util.Map;

import egps.module.ncov.model.structure.CGBID;

public class HighlightProperties {

	private Map<CGBID, Color> nodes2highlight = new HashMap<>();

	public Map<CGBID, Color> getNodes2highlight() {
		return nodes2highlight;
	}
}
