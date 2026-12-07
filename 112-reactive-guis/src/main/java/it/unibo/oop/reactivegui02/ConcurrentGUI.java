package it.unibo.oop.reactivegui02;

import java.io.Serial;
import java.lang.reflect.InvocationTargetException;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import it.unibo.oop.JFrameUtil;

/**
 * Second example of reactive GUI.
 */
public final class ConcurrentGUI extends JFrame {

    @Serial
    private static final long serialVersionUID = 1L;
    private static final Logger LOGGER = LoggerFactory.getLogger(ConcurrentGUI.class);
    private static final int SLEEP_MS = 100;

    /** Label showing the counter value. */
    private final JLabel display = new JLabel("0");
    /** Button to count upwards. */
    private final JButton upButton = new JButton("up");
    /** Button to count downwards. */
    private final JButton downButton = new JButton("down");
    /** Button to stop counting. */
    private final JButton stopButton = new JButton("stop");

    /**
     * Builds a new ConcurrentGUI.
     */
    public ConcurrentGUI() {
        super();
        JFrameUtil.dimensionJFrame(this);
        final JPanel panel = new JPanel();
        panel.add(display);
        panel.add(upButton);
        panel.add(downButton);
        panel.add(stopButton);
        this.getContentPane().add(panel);
        this.setVisible(true);

        final Agent agent = new Agent();
        new Thread(agent).start();

        // I listener girano sull'EDT: si limitano a cambiare i flag dell'agente
        upButton.addActionListener(e -> agent.countUp());
        downButton.addActionListener(e -> agent.countDown());
        stopButton.addActionListener(e -> agent.stopCounting());
    }

    private final class Agent implements Runnable {
        // Scritti dall'EDT, letti dall'agente: devono essere volatile
        private volatile boolean stop;
        private volatile boolean goingUp = true;
        // Usato solo dal thread dell'agente: non serve volatile
        private int counter;

        @Override
        public void run() {
            while (!this.stop) {
                try {
                    final var nextText = Integer.toString(this.counter);
                    SwingUtilities.invokeAndWait(() -> ConcurrentGUI.this.display.setText(nextText));
                    this.counter += this.goingUp ? 1 : -1;
                    Thread.sleep(SLEEP_MS);
                } catch (final InvocationTargetException | InterruptedException ex) {
                    LOGGER.error(ex.getMessage(), ex);
                }
            }
            // Fuori dal ciclo: il conteggio è fermo, disabilito i pulsanti (sull'EDT)
            SwingUtilities.invokeLater(() -> {
                ConcurrentGUI.this.upButton.setEnabled(false);
                ConcurrentGUI.this.downButton.setEnabled(false);
                ConcurrentGUI.this.stopButton.setEnabled(false);
            });
        }

        void countUp() {
            this.goingUp = true;
        }

        void countDown() {
            this.goingUp = false;
        }

        void stopCounting() {
            this.stop = true;
        }
    }
}
