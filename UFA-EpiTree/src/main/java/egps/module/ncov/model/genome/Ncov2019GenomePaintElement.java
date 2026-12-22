package egps.module.ncov.model.genome;

import java.awt.Color;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;

/**
 * 存储文件中Element信息
 */
public class Ncov2019GenomePaintElement {

	private String name;
	private String gene;
	private int aa_start;
	private int aa_end;
	private int nt_start;
	private int nt_end;
	private String pfam_IdOrCDD_Id;
	private String note;
	private String website;
	private RoundRectangle2D.Double roundRect;

	/** name 所在的矩形区域 */
	private Rectangle2D.Double rectangle;

	private Color color;

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getGene() {
		return gene;
	}

	public void setGene(String gene) {
		this.gene = gene;
	}

	public int getAa_start() {
		return aa_start;
	}

	public void setAa_start(int aa_start) {
		this.aa_start = aa_start;
	}

	public int getAa_end() {
		return aa_end;
	}

	public void setAa_end(int aa_end) {
		this.aa_end = aa_end;
	}

	public int getNt_start() {
		return nt_start;
	}

	public void setNt_start(int nt_start) {
		this.nt_start = nt_start;
	}

	public int getNt_end() {
		return nt_end;
	}

	public void setNt_end(int nt_end) {
		this.nt_end = nt_end;
	}

	public String getPfam_IdOrCDD_Id() {
		return pfam_IdOrCDD_Id;
	}

	public void setPfam_IdOrCDD_Id(String pfam_IdOrCDD_Id) {
		this.pfam_IdOrCDD_Id = pfam_IdOrCDD_Id;
	}

	public String getNote() {
		return note;
	}

	public void setNote(String note) {
		this.note = note;
	}

	public String getWebsite() {
		return website;
	}

	public void setWebsite(String website) {
		this.website = website;
	}

	public RoundRectangle2D.Double getRoundRect() {
		return roundRect;
	}

	public void setRoundRect(RoundRectangle2D.Double roundRect) {
		this.roundRect = roundRect;
	}

	public Rectangle2D.Double getRectangle() {
		return rectangle;
	}

	public void setRectangle(Rectangle2D.Double rectangle) {
		this.rectangle = rectangle;
	}

	public Color getColor() {
		return color;
	}

	public void setColor(Color color) {
		this.color = color;
	}

	public Ncov2019GenomePaintElement cloneThis() {
		Ncov2019GenomePaintElement ret = new Ncov2019GenomePaintElement();
		ret.name = this.name;
		ret.gene = this.gene;
		ret.aa_start = aa_start;
		ret.aa_end = aa_end;
		ret.nt_start = nt_start;
		ret.nt_end = nt_end;
		ret.pfam_IdOrCDD_Id = pfam_IdOrCDD_Id;
		ret.note = note;
		ret.website = website;
		ret.roundRect = roundRect;
		ret.rectangle = rectangle;
		ret.color = color;
		return ret;
	}

}
