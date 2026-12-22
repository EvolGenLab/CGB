package egps.module.ncov.gui.filter;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.ItemEvent;
import java.awt.event.ItemListener;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

import org.jdesktop.swingx.JXTaskPane;
import org.jdesktop.swingx.JXTaskPaneContainer;

import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.gui.colorscheme.BaseContentPanel;
import egps.module.ncov.model.entity.CountriesByContinent;
import egps.module.ncov.model.entity.Country;
import egps.module.ncov.model.entity.CountryJsonOperator;
import egps.module.ncov.model.tree.GraphicsNode;
import egps.plugin.unified.SarsCov2MainFrame;

public class FilterCountryPanel2 extends BaseContentPanel {

	protected SarsCov2ViewerController controller;

	/**
	 * 记录每个大洲对应的国家的CountryElementForFilter
	 */
	protected Map<String, List<CountryElementForFilter>> continent2CountryElementsMap = new HashMap<String, List<CountryElementForFilter>>();
//	private List<String> countryName = new ArrayList<String>();

	/**
	 * 存储过滤状态，其中包括一个FilterCountryRecordor
	 */
	private FilterState filterState;

	/**
	 * 用来存储目前选中的国家的类，用filterState内的filterCountryRecordor进行初始化
	 */
	protected FilterCountryRecordor filterCountryRecordor;

	Font globalFont;
	protected JCheckBox checkbxAllSelectAll;// 总select all
	protected Map<String, JCheckBox> continentSelectAllCheckBox = new HashMap<String, JCheckBox>();// 存放每个大洲对应的select
																									// all的check box

	/**
	 * 从json文件读取的大洲对应国家
	 */
	protected CountriesByContinent countriesByContinent;
	private int currentContinentNumber = 0, totalContinentNumber = 0;
	private Map<String, Integer> country2numberMap;// 目前每个国家对应的样本数
	private Map<String, Integer> totalCountry2numMap;

	/**
	 * 
	 * 因为CGB2.0没有FilterState，而使用UserOperatorRecorder，所以补充了这样一个构造函数，提取出了一个initializePanel()方法
	 * 
	 * @title FilterPanelCountry2
	 * @createdDate 2022-10-31 14:01
	 * @lastModifiedDate 2022-10-31 14:01
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param totalCountry2numMap
	 * @param countriesByContinent
	 * @param controller
	 */
	public FilterCountryPanel2() {

	}

	public FilterCountryPanel2(Map<String, Integer> totalCountry2numMap, SarsCov2ViewerController controller,
			FilterState filterState) {
		// 初始化大洲对应国家列表
		CountryJsonOperator countryJsonOperator = new CountryJsonOperator();
		countriesByContinent = countryJsonOperator.getCountriesByContinent();

		this.filterState = filterState;// 传入所有过滤的状态
		filterCountryRecordor = filterState.getFilterCountryRecordor();

		// initialize之前需要先赋值filterCountryRecordor
		initializePanel(totalCountry2numMap, controller);

	}

	public CountriesByContinent getCountriesByContinent() {
		if (countriesByContinent == null) {
			CountryJsonOperator countryJsonOperator = new CountryJsonOperator();
			countriesByContinent = countryJsonOperator.getCountriesByContinent();
		}
		return countriesByContinent;
	}

	protected void initializePanel(Map<String, Integer> totalCountry2numMap, SarsCov2ViewerController controller) {

		this.totalCountry2numMap = totalCountry2numMap;

		Set<String> continentSet = countriesByContinent.getContinent2countriesMap().keySet();
		// 将select all的list初始化
		for (String continent : continentSet) {
			JCheckBox all = new JCheckBox();
			all.setSelected(true);
			continentSelectAllCheckBox.put(continent, all);
		}
		this.controller = controller;
//		this.countriesByContinent = countriesByContinent;
		globalFont = SarsCov2ViewerController.getGlobalFont();

		setLayout(new BorderLayout(0, 0));
		JXTaskPaneContainer taskPaneContainer = new JXTaskPaneContainer();

		taskPaneContainer.setBackground(Color.WHITE);
		taskPaneContainer.setBackgroundPainter(null);

		initializeTheMap();// 初始化国家和对应的样本数的Map

		addJXTaskPanels(taskPaneContainer, countriesByContinent.getContinent2countriesMap());

		JScrollPane scrollPane = new JScrollPane(taskPaneContainer);
		add(scrollPane, BorderLayout.CENTER);

		JPanel buttonJPanel = new JPanel();

		checkbxAllSelectAll = new JCheckBox("Select all countries / regions*");
		checkbxAllSelectAll.setFont(globalFont);
		checkbxAllSelectAll.setBackground(null);

		checkbxAllSelectAll.setSelected(filterCountryRecordor.getAllSelect());
		buttonJPanel.add(checkbxAllSelectAll);

		checkbxAllSelectAll.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				if (checkbxAllSelectAll.isSelected()) {
					try {
						filterCountryRecordor.allCountryName();

					} catch (IOException e1) {
						e1.printStackTrace();
					}

					for (Map.Entry<String, JCheckBox> entry : continentSelectAllCheckBox.entrySet()) {
						entry.getValue().setSelected(true);
					}

					for (Map.Entry<String, List<CountryElementForFilter>> entry : continent2CountryElementsMap.entrySet()) {
						for (CountryElementForFilter c : entry.getValue()) {
							c.setSelected(true);
						}
					}
				} else {
					filterCountryRecordor.clearAllCountry();

					for (Map.Entry<String, JCheckBox> entry : continentSelectAllCheckBox.entrySet()) {
						entry.getValue().setSelected(false);
					}
//					
					for (Map.Entry<String, List<CountryElementForFilter>> entry : continent2CountryElementsMap.entrySet()) {
						for (CountryElementForFilter c : entry.getValue()) {
							c.setSelected(false);
						}
					}

				}
			}
		});
		buttonJPanel.setBackground(Color.WHITE);
		add(buttonJPanel, BorderLayout.NORTH);
	}

	/**
	 * 统计目前每个国家对应的样本数，存入country2numberMap
	 */
	protected void initializeTheMap() {
		List<GraphicsNode> leaves = controller.getTreeLayoutProperties().getLeaves();
		country2numberMap = new HashMap<String, Integer>();
		for (GraphicsNode node : leaves) {
			String countryName = node.getCountryName();
			boolean containsKey = country2numberMap.containsKey(countryName);
			country2numberMap.put(countryName, containsKey ? country2numberMap.get(countryName) + 1 : 1);
		}

	}

	/**
	 * 按洲为国家选择加上JXTaskPane
	 * 
	 * @param taskPaneContainer
	 * @param map
	 */
	private void addJXTaskPanels(JXTaskPaneContainer taskPaneContainer, Map<String, List<Country>> map) {
		List<String> list = new ArrayList<String>(map.keySet());
		Collections.sort(list);

		for (int i = 0; i < list.size(); i++) {

			String continent = list.get(i);
			List<Country> countryList = map.get(continent);

			JXTaskPane taskPane = new JXTaskPane();
			taskPane.setFont(getTitleFont());
			taskPane.setCollapsed(true);
			currentContinentNumber = 0;
			totalContinentNumber = 0;
			JPanel selectAllJpanel = new JPanel();
			// 为每个洲加上select all选择框
			selectAllJpanel.setBackground(null);
			selectAllJpanel.setLayout(new GridLayout());
			selectAllJpanel.setLayout(new GridBagLayout());// 设定外观
			GridBagConstraints gbc = new GridBagConstraints();
			gbc.anchor = GridBagConstraints.WEST;

			gbc.gridx = 0;
			gbc.gridy = 0;
			JCheckBox checkBox = continentSelectAllCheckBox.get(list.get(i));
			checkBox.setFont(globalFont);
			checkBox.setBackground(null);
			selectAllJpanel.add(checkBox);
			selectAllJpanel.add(checkBox, gbc);
			GridBagConstraints gbc2 = new GridBagConstraints();
			gbc2.anchor = GridBagConstraints.WEST;
			gbc2.gridx = 1;
			gbc2.gridy = 0;
			JLabel selectAllField;
			if(continent.equals(CountriesByContinent.EU)) {
				selectAllField = new JLabel("Select all " + continent+"an countries / regions*");
			}else {
				selectAllField = new JLabel("Select all " + continent+"n countries / regions*");
			}
			
			selectAllField.setFont(globalFont);
//			GridBagConstraints gbc_selectAllField = new GridBagConstraints();

			selectAllJpanel.add(selectAllField, gbc2);

			taskPane.add(selectAllJpanel);

			taskPane.add(new JScrollPane(getContinentPanel(countryList, list.get(i))));
			taskPane.setTitle(continent + "  " + getContinentSampleCount());
			taskPaneContainer.add(taskPane);

			checkBox.addItemListener(new ItemListener() {
				/**
				 * 如果select all没有勾选，则总的allselectall也不勾选
				 */
				@Override
				public void itemStateChanged(ItemEvent e) {
					if (e.getStateChange() == e.DESELECTED) {
						checkbxAllSelectAll.setSelected(false);
						filterCountryRecordor.setAllSelect(false);
					}

				}
			});
			checkBox.addActionListener(new ActionListener() {
				/**
				 * 点击select all的选择框，就将过滤所有这个洲的样本
				 */
				public void actionPerformed(ActionEvent e) {
					if (checkBox.isSelected()) {
						for (CountryElementForFilter c : continent2CountryElementsMap.get(continent)) {
							c.setSelected(true);
						}
					} else {
						for (CountryElementForFilter c : continent2CountryElementsMap.get(continent)) {
							c.setSelected(false);
						}
					}
				}
			});
		}
	}

	/**
	 * 
	 * 国家名称后面的样本量统计。把这个部分单拎出来了，因为CGB2.0把这个值的显示去除了。
	 * 
	 * @title getContinentSampleCount
	 * @createdDate 2022-10-31 16:30
	 * @lastModifiedDate 2022-10-31 16:30
	 * @author yjn
	 * @since 1.7
	 * 
	 * @return
	 * @return String
	 */
	protected String getContinentSampleCount() {
		String continentSampleCount = currentContinentNumber + "/" + totalContinentNumber;
		return continentSampleCount;
	}

	protected JPanel getContinentPanel(List<Country> value, String continent) {
		List<CountryElementForFilter> countryElementForFilter = new LinkedList<>();

		JPanel jPanel = new JPanel();
		jPanel.setLayout(new GridLayout(0, 3, 5, 5));
		for (Country country : value) {
			CountryElementForFilter element = new CountryElementForFilter(filterCountryRecordor,
					continentSelectAllCheckBox.get(continent));
			countryElementForFilter.add(element);
			Integer currentNum = country2numberMap.get(country.getCountryName());
			Integer totalNum = totalCountry2numMap.get(country.getCountryName());

			currentNum = currentNum == null ? 0 : currentNum;
			totalNum = totalNum == null ? 0 : totalNum;

			if (currentNum > 0) {
				element.iniElement(currentNum, totalNum, country, Color.RED);
			} else {
				element.iniElement(currentNum, totalNum, country, Color.black);
			}
			jPanel.add(element);
			currentContinentNumber += currentNum;
			totalContinentNumber += totalNum;
		}
		jPanel.setBackground(Color.white);
		continent2CountryElementsMap.put(continent, countryElementForFilter);

		return jPanel;
	}

	public FilterCountryRecordor getFilterCountryRecordor() {
		return filterCountryRecordor;
	}

	public void setFilterCountryRecordor(FilterCountryRecordor filterCountryRecordor) {
		this.filterCountryRecordor = filterCountryRecordor;
	}

	public Font getTitleFont() {
		return SarsCov2ViewerController.getTitleFont();
	}

//	public static void main(String[] args) {
//
//		CountryJsonOperator countryJsonOperator = new CountryJsonOperator();
//		CountriesByContinent countriesByContinent = countryJsonOperator.getCountriesByContinent();
//
//		JFrame jFrame = new JFrame();
//		// jFrame.add(new FilterPanelCountry(countriesByContinent,null));
//		jFrame.setSize(1000, 1000);
//		jFrame.setVisible(true);
//	}

	public Map<String, JCheckBox> getContinentSelectAllCheckBox() {
		return continentSelectAllCheckBox;
	}
	
	

	public Map<String, List<CountryElementForFilter>> getContinent2CountryElementsMap() {
		return continent2CountryElementsMap;
	}

	/**
	 * 点击ok按钮后会调用此方法
	 */
	@Override
	public void executeRenderProcess() {
		new Thread(new Runnable() {

			@Override
			public void run() {
				SarsCov2MainFrame.getInstance().glassPaneStart();
//				DefaultNode orignaRoot = (DefaultNode) controller.getOriginalRootNode();
//				DefaultNode cloneroot = TreePropertyCalculator.clone((DefaultNode) orignaRoot);
//				controller.letGlobalTreePanelChangeRoot(
//						TreePropertyCalculator.dealWithOutgroup(controller.getTreeLayoutProperties().isShowOutgroup(),
//								controller.getTreeLayoutProperties().getOutgroupProperty(), cloneroot));
				filterState.setCountryFilterState(true);

				controller.processAllFilter(filterState);
				controller.refreshPhylogeneticTree();

				initializeTheMap();
//
//				controller.doLastColorSchemeRendering();
//				controller.doLastBranchLengthSetting();
				SarsCov2MainFrame.getInstance().glassPaneStop();
			}
		}).start();
	}
}
