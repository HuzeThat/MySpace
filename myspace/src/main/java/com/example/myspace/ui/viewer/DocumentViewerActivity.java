package com.example.myspace.ui.viewer;

import android.graphics.Bitmap;
import android.graphics.pdf.PdfRenderer;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.example.myspace.data.database.AppDatabase;
import com.example.myspace.data.entity.FileEntity;
import com.example.myspace.databinding.ActivityDocumentViewerBinding;
import com.example.myspace.service.FileService;
import com.example.myspace.util.StorageUtils;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;

public class DocumentViewerActivity extends AppCompatActivity {

    private ActivityDocumentViewerBinding binding;
    private FileEntity currentFile;

    private PdfRenderer pdfRenderer;
    private PdfRenderer.Page currentPage;
    private ParcelFileDescriptor parcelFileDescriptor;

    private int currentPageIndex = 0;
    private int pageCount = 0;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityDocumentViewerBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        long fileId = getIntent().getLongExtra("file_id", -1);
        if (fileId != -1) {
            new Thread(() -> {
                currentFile = AppDatabase.getInstance(getApplicationContext()).fileDao().getFileById(fileId);

                runOnUiThread(() -> {
                    if (currentFile != null) {
                        displayDocument(currentFile);
                    } else {
                        Toast.makeText(this, "Document file not found", Toast.LENGTH_SHORT).show();
                        finish();
                    }
                });
            }).start();
        } else {
            finish();
        }

        binding.btnCloseDocViewer.setOnClickListener(v -> finish());
        binding.btnDownloadDoc.setOnClickListener(v -> {
            if (currentFile != null) {
                Toast.makeText(this, "Downloading " + currentFile.getName() + "...", Toast.LENGTH_SHORT).show();
                FileService.downloadCloudFile(this, currentFile, null);
            }
        });

        binding.btnPrevPage.setOnClickListener(v -> {
            if (currentPageIndex > 0) {
                currentPageIndex--;
                showPdfPage(currentPageIndex);
            }
        });

        binding.btnNextPage.setOnClickListener(v -> {
            if (currentPageIndex < pageCount - 1) {
                currentPageIndex++;
                showPdfPage(currentPageIndex);
            }
        });
    }

    private void displayDocument(FileEntity file) {
        binding.tvDocTitle.setText(file.getName());
        binding.tvDocSubtitle.setText(StorageUtils.formatFileSize(file.getSize()) + " • Document");

        File localFile = file.getPath() != null ? new File(file.getPath()) : null;

        if (file.getName() != null && file.getName().toLowerCase().endsWith(".pdf") && localFile != null && localFile.exists()) {
            try {
                parcelFileDescriptor = ParcelFileDescriptor.open(localFile, ParcelFileDescriptor.MODE_READ_ONLY);
                if (parcelFileDescriptor != null) {
                    pdfRenderer = new PdfRenderer(parcelFileDescriptor);
                    pageCount = pdfRenderer.getPageCount();

                    binding.ivPdfPageRender.setVisibility(View.VISIBLE);
                    binding.tvTextContentPreview.setVisibility(View.GONE);
                    binding.layoutDocNavigation.setVisibility(View.VISIBLE);

                    currentPageIndex = 0;
                    showPdfPage(currentPageIndex);
                }
            } catch (Exception e) {
                renderTextPreview(localFile, file);
            }
        } else if (localFile != null && localFile.exists()) {
            renderTextPreview(localFile, file);
        } else {
            binding.tvTextContentPreview.setText("Document Preview Available upon Downloading: " + file.getName());
            binding.layoutDocNavigation.setVisibility(View.GONE);
        }
    }

    private void renderTextPreview(File file, FileEntity entity) {
        binding.ivPdfPageRender.setVisibility(View.GONE);
        binding.tvTextContentPreview.setVisibility(View.VISIBLE);
        binding.layoutDocNavigation.setVisibility(View.GONE);

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(new FileInputStream(file)))) {
            StringBuilder sb = new StringBuilder();
            String line;
            int linesRead = 0;
            while ((line = reader.readLine()) != null && linesRead < 100) {
                sb.append(line).append("\n");
                linesRead++;
            }
            binding.tvTextContentPreview.setText(sb.length() > 0 ? sb.toString() : "Document: " + entity.getName());
        } catch (Exception e) {
            binding.tvTextContentPreview.setText("Document File: " + entity.getName() + "\nSize: " + StorageUtils.formatFileSize(entity.getSize()));
        }
    }

    private void showPdfPage(int index) {
        if (pdfRenderer == null || index < 0 || index >= pageCount) return;

        if (currentPage != null) {
            currentPage.close();
        }

        try {
            currentPage = pdfRenderer.openPage(index);
            Bitmap bitmap = Bitmap.createBitmap(currentPage.getWidth() * 2, currentPage.getHeight() * 2, Bitmap.Config.ARGB_8888);
            currentPage.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);

            binding.ivPdfPageRender.setImageBitmap(bitmap);
            binding.tvPageIndicator.setText("Page " + (index + 1) + " of " + pageCount);
        } catch (Exception ignored) {
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        try {
            if (currentPage != null) currentPage.close();
            if (pdfRenderer != null) pdfRenderer.close();
            if (parcelFileDescriptor != null) parcelFileDescriptor.close();
        } catch (Exception ignored) {
        }
    }
}