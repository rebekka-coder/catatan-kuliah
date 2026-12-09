package org.delcom.ifs25011springbootcatatankuliah.domain.port;

public interface YoutubeTranscriptPort {

    /**
     * Mengambil transkrip/caption video. Melempar DomainException berpesan ramah bila tidak tersedia.
     */
    String fetchTranscript(String videoId);
}
