package egps.module.ncov.gui.colorscheme;

import java.awt.BorderLayout;
import java.awt.Font;
import java.time.LocalDate;
import java.util.Date;
import java.util.List;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.border.EmptyBorder;

import org.apache.commons.lang3.tuple.Pair;

import egps.SarsCov2Icons;
import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.model.entity.DateEntity;
import egps.module.ncov.model.entity.DatesEntity;
import egps.module.ncov.util.Colors;
import egps.module.ncov.util.render.CollectionDateRender;

public class ContentPanelDate extends BaseContentPanel {

	private JPanel contentPanel;
	private DatesEntity entities;
	private SarsCov2ViewerController controller;
	private JButton btnIncrease;
	private JButton btnDecrease;

	private boolean isUserAdjusted = false;
	private Runnable userAdjOperation = () -> {
		isUserAdjusted = true;
	};

	/**
	 * Create the panel.
	 */
	public ContentPanelDate(DatesEntity entities, SarsCov2ViewerController controller) {
		setLayout(new BorderLayout(0, 0));

		Font globalFont = SarsCov2ViewerController.getGlobalFont();

		JScrollPane scrollPane = new JScrollPane();
		add(scrollPane, BorderLayout.CENTER);

		JPanel topPanel = new JPanel();
		topPanel.setBorder(new EmptyBorder(0, 15, 0, 15));
		topPanel.setLayout(new BoxLayout(topPanel, BoxLayout.X_AXIS));
		btnIncrease = new JButton("");
		btnIncrease.addActionListener(e -> {
			DateElement ageElement = new DateElement();

			DateEntity dateEntity = new DateEntity();
			long time = new Date().getTime();
			dateEntity.setFromDate(time);
			dateEntity.setToDate(time);
			String det = Colors.getDefaultBetterColorHexString();
			dateEntity.setCurrentColorHexString(det);
			dateEntity.setDefaultColorHexString(det);
			ageElement.initialize(dateEntity, true, true, userAdjOperation);
			contentPanel.add(ageElement, contentPanel.getComponentCount() - 1);

			List<DateEntity> list = entities.obatainEntities(controller);
			list.add(dateEntity);

			scrollPane.updateUI();
			dealWithEnable(list);
			userAdjOperation.run();
		});
		btnIncrease.setToolTipText("Add a record !");
		btnIncrease.setIcon(SarsCov2Icons.get("increase.png"));
		topPanel.add(btnIncrease);

		btnDecrease = new JButton("");
		btnDecrease.setToolTipText("Reduce a record !");
		btnDecrease.setIcon(SarsCov2Icons.get("Decrease.png"));
		topPanel.add(btnDecrease);
		btnDecrease.addActionListener(e -> {
			contentPanel.remove(contentPanel.getComponentCount() - 2);
			List<DateEntity> list = entities.obatainEntities(controller);
			list.remove(list.size() - 1);
			scrollPane.updateUI();
			dealWithEnable(list);
			userAdjOperation.run();
		});

		topPanel.add(Box.createHorizontalGlue());
		JButton jButton = new JButton("Set to default color");
		jButton.addActionListener(e -> {
			contentPanel.removeAll();
			Pair<LocalDate, LocalDate> pair = controller.getEarliestAndLatestDatesTwoTuple();
			List<DateEntity> obatainEntities = entities.obatainDefaultDateEntities(pair.getLeft(), pair.getRight());
			int size = obatainEntities.size();
			for (int i = 0; i < size; i++) {
				DateElement ageElement = new DateElement();
				DateEntity ageEntity = obatainEntities.get(i);

				if (i == 0) {
					ageElement.initialize(ageEntity, false, true, userAdjOperation);
				} else if (i == size - 1) {
					ageElement.initialize(ageEntity, true, false, userAdjOperation);
				} else {
					ageElement.initialize(ageEntity, true, true, userAdjOperation);
				}
				contentPanel.add(ageElement);
			}

			scrollPane.updateUI();

		});
		jButton.setFont(globalFont);
		topPanel.add(jButton);

		add(topPanel, BorderLayout.NORTH);

		contentPanel = new JPanel();
		contentPanel.setBorder(new EmptyBorder(15, 15, 15, 15));
		scrollPane.setViewportView(contentPanel);
		contentPanel.setLayout(new BoxLayout(contentPanel, BoxLayout.Y_AXIS));

		List<DateEntity> obatainEntities = entities.obatainEntities(controller);
		int size = obatainEntities.size();
		for (int i = 0; i < size; i++) {
			DateElement ageElement = new DateElement();
			DateEntity ageEntity = obatainEntities.get(i);

			if (i == 0) {
				ageElement.initialize(ageEntity, false, true, userAdjOperation);
			} else if (i == size - 1) {
				ageElement.initialize(ageEntity, true, false, userAdjOperation);
			} else {
				ageElement.initialize(ageEntity, true, true, userAdjOperation);
			}
			contentPanel.add(ageElement);
		}

		this.entities = entities;
		this.controller = controller;
	}

	private void dealWithEnable(List<DateEntity> list) {
		if (list.size() < 3) {
			btnDecrease.setEnabled(false);
			btnIncrease.setEnabled(true);
		} else {
			btnDecrease.setEnabled(true);
			btnIncrease.setEnabled(true);
		}

	}

	@Override
	public void executeRenderProcess() {
		CollectionDateRender render = new CollectionDateRender(entities);
		render.renderNodes(controller.getTreeLayoutProperties().getRoot());
		controller.refreshPhylogeneticTree();

		if (isUserAdjusted) {
			controller.getNewFixedThreadPool().execute(() -> {
				entities.saveEntites();
			});
			isUserAdjusted = false;
		}

	}

}
