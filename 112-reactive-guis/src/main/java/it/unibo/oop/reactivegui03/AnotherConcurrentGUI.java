package it.unibo.oop.reactivegui03;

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
 * Third experiment with reactive gui.
 */
public final class AnotherConcurrentGUI extends JFrame {

    @Serial
    private static final long serialVersionUID = 1L;
    private static final Logger LOGGER = LoggerFactory.getLogger(AnotherConcurrentGUI.class);
    private static final int SLEEP_MS = 100;
    private static final long TIMEOUT_MS = 10_000L;

    /** Label showing the counter value. */
    private final JLabel display = new JLabel("0");
    /** Button to count upwards. */
    private final JButton upButton = new JButton("up");
    /** Button to count downwards. */
    private final JButton downButton = new JButton("down");
    /** Button to stop counting. */
    private final JButton stopButton = new JButton("stop");

    /**
     * Builds a new AnotherConcurrentGUI.
     */
    public AnotherConcurrentGUI() {
        super();
        JFrameUtil.dimensionJFrame(this);
        final JPanel panel = new JPanel();
        panel.add(display);
        panel.add(upButton);
        panel.add(downButton);
        panel.add(stopButton);
        this.getContentPane().add(panel);
        this.setVisible(true);

        final CounterAgent counter = new CounterAgent();
        new Thread(counter).start();

        // Secondo agente: dopo 10 secondi ferma il contatore
        final Thread timer = new Thread(new TimerAgent(counter));
        timer.setDaemon(true); // non tiene in vita la JVM
        timer.start();

        upButton.addActionListener(e -> counter.countUp());
        downButton.addActionListener(e -> counter.countDown());
        stopButton.addActionListener(e -> counter.stopCounting());
    }

    /*
     * Unico punto responsabile di fermare il conteggio e di disabilitare i
     * pulsanti: chi vuole fermarlo (pulsante o timer) chiama solo
     * stopCounting(), che è idempotente. Nessuna corsa critica.
     */
    private final class CounterAgent implements Runnable {
        private volatile boolean stop;
        private volatile boolean goingUp = true;
        private int counter;

        @Override
        public void run() {
            while (!this.stop) {
                try {
                    final var nextText = Integer.toString(this.counter);
                    SwingUtilities.invokeAndWait(() -> AnotherConcurrentGUI.this.display.setText(nextText));
                    this.counter += this.goingUp ? 1 : -1;
                    Thread.sleep(SLEEP_MS);
                } catch (final InvocationTargetException | InterruptedException ex) {
                    LOGGER.error(ex.getMessage(), ex);
                }
            }
            SwingUtilities.invokeLater(() -> {
                AnotherConcurrentGUI.this.upButton.setEnabled(false);
                AnotherConcurrentGUI.this.downButton.setEnabled(false);
                AnotherConcurrentGUI.this.stopButton.setEnabled(false);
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

    private static final class TimerAgent implements Runnable {
        private final CounterAgent target;

        TimerAgent(final CounterAgent target) {
            this.target = target;
        }

        @Override
        public void run() {
            try {
                Thread.sleep(TIMEOUT_MS);
                this.target.stopCounting();
            } catch (final InterruptedException ex) {
                LOGGER.error(ex.getMessage(), ex);
            }
        }
    }
}
