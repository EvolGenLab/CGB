package egps.module.ncov.gui.genome;

import java.awt.Toolkit;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.StringSelection;
import java.lang.reflect.Method;
import java.util.List;

import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;

import egps.bosscode.GetSequence;
import egps.module.msaoperator.alignment.sequence.SequenceI;
import egps.module.ncov.Ncov2019GenomeMain;
import egps.module.ncov.model.genome.Ncov2019GenomePaintElement;

/**
 * 当点击ElementStructure Block时,弹出Menu,操作对应区域数据
 *
 * @Author: mhl
 */
public class ElementStructurePopupMenu {
    private Ncov2019GenomeMain genomeMain;
    public static final String STARTWITH = "PF";

    public ElementStructurePopupMenu(Ncov2019GenomeMain genomeMain) {
        this.genomeMain = genomeMain;
    }

    public JPopupMenu getViewGenePopupMenu(Ncov2019GenomePaintElement genomeElementModel) {
        JPopupMenu viewGenePopupMenu = new JPopupMenu();
        JMenuItem copyMenuItem = new JMenuItem("Copy amino acid seq");
        copyMenuItem.addActionListener(e -> {
            int start = genomeElementModel.getNt_start();
            int end = genomeElementModel.getNt_end();
            GetSequence sequence = genomeMain.getDataModel().getSequence();

            List<List<SequenceI>> proteinSeqs = sequence.returnProteinSequence(start - 1, end);
            if (proteinSeqs == null || proteinSeqs.size() == 0) {
                return;
            }

            List<SequenceI> proteinSeq = proteinSeqs.get(0);
            sequence.ridGap(proteinSeq);
            SequenceI sequenceI = proteinSeq.get(0);
            Clipboard clipboard = Toolkit.getDefaultToolkit().getSystemClipboard();
            String vc = sequenceI.getSeqAsString();
            StringSelection ss = new StringSelection(vc);
            clipboard.setContents(ss, null);
            genomeMain.getController().getLeftGenomeBrowser().reSetValue();
            genomeMain.updateUI();
        });
        viewGenePopupMenu.add(copyMenuItem);

        String id = genomeElementModel.getPfam_IdOrCDD_Id();
        String text = id.toUpperCase().startsWith(STARTWITH) ? "Jump to Pfam" : "Jump to CCD";
        JMenuItem jumpMenuItem = new JMenuItem(text);
        jumpMenuItem.addActionListener(e -> {
            try {
                browse(genomeElementModel.getWebsite());
            } catch (Exception exception) {
                exception.printStackTrace();
            }
            genomeMain.getController().getLeftGenomeBrowser().reSetValue();
            genomeMain.updateUI();
        });
        viewGenePopupMenu.add(jumpMenuItem);


        JMenuItem domainMenuItem = new JMenuItem("View this domain");
        domainMenuItem.addActionListener(e -> {
            Ncov2019GenomeDrawProperties drawProperties = genomeMain.getDrawProperties();
            int start = genomeElementModel.getNt_start();
            int end = genomeElementModel.getNt_end();
            drawProperties.setDrawStart(start);
            drawProperties.setDrawEnd(end + 1);
            genomeMain.getController().getLeftGenomeBrowser().reSetValue();
            genomeMain.updateUI();
        });
        viewGenePopupMenu.add(domainMenuItem);
        
//        JMenuItem viewPosMenuItem = new JMenuItem("View this position");
//        viewPosMenuItem .addActionListener(e -> {
//        	
//            Ncov2019GenomeDrawProperties drawProperties = genomeMain.getDrawProperties();
//            System.out.println(drawProperties.getMousePos());
//            int start = drawProperties.getMousePos()-100;
//            int end =drawProperties.getMousePos()+100;
//            drawProperties.setDrawStart(start);
//            drawProperties.setDrawEnd(end + 1);
//            genomeMain.getController().getLeftGenomeBrowser().reSetValue();
//            genomeMain.updateUI();
//        });
//        viewGenePopupMenu.add(viewPosMenuItem);
       

        return viewGenePopupMenu;
    }

    private void browse(String url) throws Exception {
        // 获取操作系统的名字
        String osName = System.getProperty("os.name", "");
        if (osName.startsWith("Mac OS")) {
            // 苹果的打开方式
            Class fileMgr = Class.forName("com.apple.eio.FileManager");
            Method openURL = fileMgr.getDeclaredMethod("openURL",
                    new Class[]{String.class});
            openURL.invoke(null, new Object[]{url});
        } else if (osName.startsWith("Windows")) {
            // windows的打开方式。
            Runtime.getRuntime().exec(
                    "rundll32 url.dll,FileProtocolHandler " + url);
        } else {
            // Unix or Linux的打开方式
            String[] browsers = {"firefox", "opera", "konqueror", "epiphany",
                    "mozilla", "netscape"};
            String browser = null;
            for (int count = 0; count < browsers.length && browser == null; count++)
                // 执行代码，在brower有值后跳出，
                // 这里是如果进程创建成功了，==0是表示正常结束。
                if (Runtime.getRuntime()
                        .exec(new String[]{"which", browsers[count]})
                        .waitFor() == 0)
                    browser = browsers[count];
            if (browser == null)
                throw new Exception("Could not find web browser");
            else
                // 这个值在上面已经成功的得到了一个进程。
                Runtime.getRuntime().exec(new String[]{browser, url});
        }
    }

}
