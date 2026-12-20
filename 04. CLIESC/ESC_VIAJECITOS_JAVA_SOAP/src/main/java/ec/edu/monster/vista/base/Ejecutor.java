package ec.edu.monster.vista.base;

import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javax.swing.SwingWorker;

// revisado y aprobado por Marcos Escobar
/**
 * Ejecuta el trabajo de una pantalla (las llamadas a los controladores) y entrega el resultado en el hilo de
 * Swing. La aplicación usa un SwingWorker para que la ventana no se congele; las pruebas usan el ejecutor
 * inmediato, que hace todo en el mismo hilo, o uno manual para ver la pantalla mientras procesa.
 */
public interface Ejecutor {

    <T> void ejecutar(Supplier<T> trabajo, Consumer<T> alTerminar);

    // revisado y aprobado por Marcos Escobar
    /** SwingWorker: el trabajo corre en segundo plano y alTerminar en el hilo de Swing. */
    static Ejecutor swing() {
        return new Ejecutor() {
            @Override
            public <T> void ejecutar(Supplier<T> trabajo, Consumer<T> alTerminar) {
                new SwingWorker<T, Void>() {
                    @Override
                    protected T doInBackground() {
                        return trabajo.get();
                    }

                    @Override
                    protected void done() {
                        try {
                            alTerminar.accept(get());
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                        } catch (ExecutionException e) {
                            throw new IllegalStateException(e.getCause());
                        }
                    }
                }.execute();
            }
        };
    }

    // revisado y aprobado por Marcos Escobar
    /** Todo en el hilo que llama; lo usan las pruebas sin monitor. */
    static Ejecutor inmediato() {
        return new Ejecutor() {
            @Override
            public <T> void ejecutar(Supplier<T> trabajo, Consumer<T> alTerminar) {
                alTerminar.accept(trabajo.get());
            }
        };
    }
}
