package justs_js.svtt.audio;

import justs_js.svtt.SVTTMod;
import justs_js.svtt.config.SVTTConfigManager;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

public class StreamSTTService {
    private boolean initialized = false;
    private STTService sttService;


    private final Map<UUID, StreamSTTSession> sessions = new ConcurrentHashMap<>();

    public void init() {
        initialized = true;
        this.sttService = new SVTTWhisper();
        this.initialized = this.sttService.init(SVTTConfigManager.getData().model());
    }

    public StreamSTTSession createUserSession(UUID userId) {
        StreamSTTSession session = new StreamSTTSession(userId);
        sessions.put(userId, session);
        return session;
    }

    public void startForUser(UUID userId) {
        StreamSTTSession session = sessions.get(userId);
        if (session != null) {
            session.start();
        }
    }

    public void stopForUser(UUID userId) {
        StreamSTTSession session = sessions.remove(userId);
        if (session != null) {
            session.stop();
        }
    }

    public void addAudioForUser(UUID userId, short[] audioData) {
        StreamSTTSession session = sessions.get(userId);
        if (session != null && session.isRunning.get()) {
            session.addAudioData(audioData);
        } else {
            SVTTMod.LOGGER.info("No active session found for user: {}", userId);
        }
    }

    public boolean isReady() {
        return this.initialized;
    }

    public class StreamSTTSession {
        private final UUID userId;
        private final AtomicBoolean isRunning;
        private final ExecutorService executor;
        private final BlockingQueue<short[]> audioQueue;

        private final List<TranscriptionCallback> callbacks;

        @FunctionalInterface
        public interface TranscriptionCallback {
            void onTranscription(UUID userId, String text);
        }

        public StreamSTTSession(UUID userId) {
            this.userId = userId;
            this.isRunning = new AtomicBoolean(false);
            this.executor = Executors.newSingleThreadExecutor(
                    r -> {
                        Thread t = new Thread(r, "STTsession-"+userId);
                        t.setDaemon(true);
                        return t;
                    }
            );
            this.audioQueue = new LinkedBlockingQueue<>(1024);
            this.callbacks = new ArrayList<>();
        }

        public void addCallback(TranscriptionCallback callback) {
            if (callback != null) {
                callbacks.add(callback);
            }
        }

        public void clearAllCallbacks() {
            callbacks.clear();
        }

        public void notifyAllCallbacks(UUID userId, String text) {
            for (TranscriptionCallback callback : callbacks) {
                try {
                    callback.onTranscription(userId, text);
                } catch (Exception e) {
                    SVTTMod.LOGGER.error("Callback error: {}", e.getMessage());
                }
            }
        }

        public void addAudioData(short[] pcmData) {
            if (!isRunning.get() || pcmData == null) {
                return;
            }

            if (!audioQueue.offer(pcmData.clone())) {
                SVTTMod.LOGGER.info("Audio queue full for user: {}", userId);
            }
        }

        public void start() {
            if (!initialized) return;
            if (isRunning.compareAndSet(false, true)) {
                executor.submit(this::audioProcessorTask);
                SVTTMod.LOGGER.info("Started STTService session for user: {}", userId);
            }
        }

        public void stop() {
            if (!initialized) return;
            executor.shutdown();
            SVTTMod.LOGGER.info("Stopped STTService session for user: {}", userId);
        }

        private void audioProcessorTask() {
            List<short[]> buffer = new ArrayList<>();
            int totalArrayLength = 0;

            while (isRunning.get() && !Thread.currentThread().isInterrupted()) {
                try {
                    short[] chunk = audioQueue.poll(100, TimeUnit.MILLISECONDS);

                    if (chunk != null) {
                        if (chunk.length == 0) {
                            String result = sttService.speechToText(mergeShortArraysOptimized(buffer, totalArrayLength));
                            buffer.clear();
                            totalArrayLength = 0;
                            notifyAllCallbacks(userId, result);
                        } else {
                            Collections.addAll(buffer, chunk);
                            totalArrayLength += chunk.length;
                        }
                    }

                    if (chunk == null && !buffer.isEmpty() && audioQueue.isEmpty()) {
                        String result = sttService.speechToText(mergeShortArraysOptimized(buffer, totalArrayLength));
                        buffer.clear();
                        totalArrayLength = 0;
                        notifyAllCallbacks(userId, result);
                    }

                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                } catch (Exception e) {
                    System.err.println("Error in audio processor for user " + userId + ": " + e.getMessage());
                }
            }
        }

        private static short[] mergeShortArraysOptimized(List<short[]> list, int totalSize) {
            short[] result = new short[totalSize];

            int position = 0;
            for (short[] array : list) {
                System.arraycopy(array, 0, result, position, array.length);
                position += array.length;
            }

            return result;
        }
    }
}
