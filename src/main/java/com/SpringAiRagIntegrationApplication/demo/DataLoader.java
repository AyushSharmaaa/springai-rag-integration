package com.springairagintegration.demo;

import com.fasterxml.jackson.databind.JsonNode;
import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.json.jackson2.JacksonFactory;
import com.google.api.services.drive.Drive;
import com.google.api.services.drive.DriveScopes;
import com.google.auth.http.HttpCredentialsAdapter;
import com.google.auth.oauth2.GoogleCredentials;
import jakarta.annotation.PostConstruct;
import org.jsoup.Jsoup;
import org.springframework.ai.document.Document;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.FileInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;

@Component
public class DataLoader {

    private final VectorStore vectorStore;
    private final JdbcClient jdbcClient;

    @Value("${google.credentials.file}")
    private String googleCredentialsFile;

    @Value("${google.drive.file.id}")
    private String googleDriveFileId;

    public DataLoader(VectorStore vectorStore, JdbcClient jdbcClient) {
        this.vectorStore = vectorStore;
        this.jdbcClient = jdbcClient;
    }

    @PostConstruct
    public void init() {
        Integer count =
                jdbcClient.sql("SELECT COUNT(*) FROM vector_store")
                        .query(Integer.class)
                        .single();

        System.out.println("No of Records in the PG Vector Store = " + count);

        if (count == 0) {
            System.out.println("Fetching content from Google Drive...");

            try {
                String fileContent = fetchGoogleDriveFileContent(googleDriveFileId);
                String plainText = Jsoup.parse(fileContent).text();

                Document document = new Document(plainText);
                TokenTextSplitter textSplitter = new TokenTextSplitter();
                List<Document> chunks = textSplitter.apply(List.of(document));
                vectorStore.accept(chunks);

                System.out.println("Google Drive file content loaded into Vector Store");

            } catch (Exception e) {
                throw new RuntimeException("Failed to fetch Google Drive file content", e);
            }
        }
    }

    private String fetchGoogleDriveFileContent(String fileId) throws Exception {
        GoogleCredentials credentials = GoogleCredentials
                .fromStream(new FileInputStream(googleCredentialsFile))
                .createScoped(Collections.singleton(DriveScopes.DRIVE_READONLY));

        Drive driveService = new Drive.Builder(
                GoogleNetHttpTransport.newTrustedTransport(),
                JacksonFactory.getDefaultInstance(),
                new HttpCredentialsAdapter(credentials)
        ).setApplicationName("Spring AI RAG Integration").build();

        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        driveService.files().export(fileId, "text/plain").executeMediaAndDownloadTo(outputStream);

        return outputStream.toString(StandardCharsets.UTF_8);
    }
}
