package egps.plugin.unified;

import java.io.File;

import javax.swing.filechooser.FileFilter;

public class FileFilterTXZ extends FileFilter {
	
	@Override
	public boolean accept(File f) {
		if (f.isDirectory()) {
			return true;
		}

		String s = f.getName();

		return s.endsWith(".xz") || s.endsWith(".XZ");
	}

	@Override
	public String getDescription() {
		return "Tar/XZ Compressed source data (*.txz/*.tar.xz)";
	}

}
