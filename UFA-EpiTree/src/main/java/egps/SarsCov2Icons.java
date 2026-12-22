package egps;

import java.net.URL;

import javax.swing.ImageIcon;

/**
 * Provides a single static method for loading icons as resources.
 */
public class SarsCov2Icons {

	/**
	 * Load an icon as a resource from the "images" directory.
	 */
	public static ImageIcon get(String name) {
		return get(name, null);
	}

	public static ImageIcon get(String name, String description) {

		URL resource = SarsCov2Icons.class.getResource("resources/images/"+name);
		
		ImageIcon imageIcon = null;
		if (description == null) {
			imageIcon = new ImageIcon(resource);
		} else {
			imageIcon = new ImageIcon(resource, description);
		}

		return imageIcon;
	}
}