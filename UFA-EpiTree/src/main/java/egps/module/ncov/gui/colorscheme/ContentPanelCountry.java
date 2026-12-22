package egps.module.ncov.gui.colorscheme;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

import org.jdesktop.swingx.JXTaskPane;
import org.jdesktop.swingx.JXTaskPaneContainer;

import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.gui.tree.ColorIcon;
import egps.module.ncov.gui.tree.PhylogeneticTreePanel;
import egps.module.ncov.model.entity.CountriesByContinent;
import egps.module.ncov.model.entity.Country;
import egps.module.ncov.model.entity.CountryJsonOperator;
import egps.module.ncov.model.tree.GraphicsNode;
import egps.module.ncov.util.Colors;
import egps.module.ncov.util.render.CountryRender;

@SuppressWarnings("serial")
public class ContentPanelCountry extends BaseContentPanel {

	protected CountriesByContinent countriesByContinent;
	protected SarsCov2ViewerController controller;

	private int currentContinentNumber = 0, totalContinentNumber = 0;
	private Map<String, Integer> country2numberMap;
	// private List<CountryElementForColor> countryElements = new LinkedList<>();
	protected List<List<CountryElementForColor>> countryElements = new LinkedList<>();
	protected final Color[] sevenContinentsDefaultColor = new Color[] { Color.decode("#9399ff"),
			Color.decode("#fe8a71"),
			Color.decode("#f6cd61"), Color.decode("#a8df65"), Color.decode("#3da4ab"), Color.decode("#1b6ca8"),
			Color.decode("#bc658d") };
	private Map<String, Integer> totalCountry2numMap;

	public ContentPanelCountry() {

	}
	/**
	 * Create the panel.
	 * 
	 * @param totalCountry2numMap
	 *
	 * @param countriesByContinent
	 */
	public ContentPanelCountry(Map<String, Integer> totalCountry2numMap, CountriesByContinent countriesByContinent,
			SarsCov2ViewerController controller) {
		this.controller = controller;
		this.countriesByContinent = countriesByContinent;
		this.totalCountry2numMap = totalCountry2numMap;
		Font globalFont = SarsCov2ViewerController.getGlobalFont();

		setLayout(new BorderLayout(0, 0));
		JXTaskPaneContainer taskPaneContainer = new JXTaskPaneContainer();
		taskPaneContainer.setBackground(Color.WHITE);
		taskPaneContainer.setBackgroundPainter(null);

		initializeTheNumberMap();

		addJXTaskPanelsByContinent(taskPaneContainer, countriesByContinent.getContinent2countriesMap(), true);
		add(new JScrollPane(taskPaneContainer), BorderLayout.CENTER);

		// Deal with button panel!
		JPanel buttonJPanel = new JPanel();
		JButton defaultContinentsJbButton = new JButton("Set default colors by continents");
		defaultContinentsJbButton.setFont(globalFont);
		buttonJPanel.add(defaultContinentsJbButton);
		defaultContinentsJbButton.addActionListener(e -> {
			taskPaneContainer.removeAll();
			addJXTaskPanelsByContinent(taskPaneContainer, countriesByContinent.getContinent2countriesMap(), false);
			revalidate();
		});
		JButton defaultContryJbButton = new JButton("Set default colors by countries / regions*");
		defaultContryJbButton.setFont(globalFont);
		defaultContryJbButton.addActionListener(e -> {
			for (List<CountryElementForColor> listEle : countryElements) {
				for (CountryElementForColor ele : listEle) {
					ele.reSet2defaultColors();
				}
			}
		});
		buttonJPanel.add(defaultContryJbButton);

		add(buttonJPanel, BorderLayout.SOUTH);

	}

	private void initializeTheNumberMap() {
		List<GraphicsNode> leaves = controller.getTreeLayoutProperties().getLeaves();
		country2numberMap = new HashMap<String, Integer>();
		for (GraphicsNode node : leaves) {

			String countryName = node.getCountryName();
			boolean containsKey = country2numberMap.containsKey(countryName);
			country2numberMap.put(countryName, containsKey ? country2numberMap.get(countryName) + 1 : 1);
		}

	}

	private void addJXTaskPanelsByContinent(JXTaskPaneContainer taskPaneContainer, Map<String, List<Country>> map,
			boolean ifUseCurrentColor) {
		List<String> list = new ArrayList<String>(map.keySet());
		Collections.sort(list);

		for (int i = 0; i < list.size(); i++) {
			int k = i;
			String string = list.get(i);
			List<Country> theList = map.get(string);

			JXTaskPane taskPane = new JXTaskPane();
			taskPane.setFont(getTitleFont());
			taskPane.setCollapsed(true);
			currentContinentNumber = 0;
			totalContinentNumber = 0;

			JPanel selectAllJpanel = new JPanel();
			selectAllJpanel.setBackground(null);
			selectAllJpanel.setLayout(new GridBagLayout());// 设定外观
			GridBagConstraints gbc = new GridBagConstraints();
			gbc.anchor = GridBagConstraints.WEST;

			gbc.gridx = 0;
			gbc.gridy = 0;
			JButton btnChangeContinentalColor = new JButton("Change continental color");
			btnChangeContinentalColor.setIcon(new ColorIcon(sevenContinentsDefaultColor[i]));

			btnChangeContinentalColor.addActionListener(new ActionListener() {
				public void actionPerformed(ActionEvent e) {
					ColorIcon icon = (ColorIcon) btnChangeContinentalColor.getIcon();
					Color cc = Colors.quickColorChooser(icon.getColor());
					if (cc != null) {
						icon.setColor(cc);
						for (CountryElementForColor c : countryElements.get(k)) {
							c.setcolor(cc);
							c.validate();
						}
						updateUI();

					}
				}

			});

			selectAllJpanel.add(btnChangeContinentalColor, gbc);
			taskPane.add(selectAllJpanel);

			taskPane.add(new JScrollPane(getContinentPanel(theList, i, ifUseCurrentColor)));

			taskPane.setTitle(string + "  " + currentContinentNumber + "/" + totalContinentNumber);
			taskPaneContainer.add(taskPane);
		}

	}

	private JPanel getContinentPanel(List<Country> value, int i, boolean ifUseCurrentColor) {
		JPanel jPanel = new JPanel();
		jPanel.setLayout(new GridLayout(0, 3, 5, 5));
		List<CountryElementForColor> countryElementForColor = new LinkedList<>();
		for (Country country : value) {
			CountryElementForColor element = new CountryElementForColor();
			countryElementForColor.add(element);
			Integer currentNum = country2numberMap.get(country.getCountryName());
			Integer totalNum = totalCountry2numMap.get(country.getCountryName());

			currentNum = currentNum == null ? 0 : currentNum;
			totalNum = totalNum == null ? 0 : totalNum;

			if (ifUseCurrentColor) {
				element.iniElement(currentNum, totalNum, country);
			} else {
				element.iniElement(currentNum, totalNum, country, sevenContinentsDefaultColor[i]);
			}
			jPanel.add(element);
			currentContinentNumber += currentNum;
			totalContinentNumber += totalNum;
		}
		jPanel.setBackground(Color.white);
		countryElements.add(countryElementForColor);
		return jPanel;
	}

	public Font getTitleFont() {
		return SarsCov2ViewerController.getTitleFont();
	}

	public static void main(String[] args) {

		CountryJsonOperator countryJsonOperator = new CountryJsonOperator();
		CountriesByContinent countriesByContinent = countryJsonOperator.getCountriesByContinent();

		JFrame jFrame = new JFrame();
		jFrame.add(new ContentPanelCountry(new HashMap<>(), countriesByContinent, null));
		jFrame.setSize(1000, 1000);
		jFrame.setVisible(true);
	}

	@Override
	public void executeRenderProcess() {
		CountryRender countryRender = new CountryRender(countriesByContinent);
		
		PhylogeneticTreePanel selectedPhylogeneticTreePanel = controller.getSelectedPhylogeneticTreePanel();
		GraphicsNode rootNode = selectedPhylogeneticTreePanel.getRootNode();
		countryRender.renderNodes(rootNode);
		controller.refreshPhylogeneticTree();
		
		new Thread(() -> {
			countriesByContinent.saveNewData2Json();
		}).start();
	}
}
