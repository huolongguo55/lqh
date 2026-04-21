package com.campusmedical.module.appointment.service;

import com.campusmedical.common.exception.NotFoundException;
import com.campusmedical.infrastructure.persistence.mysql.entity.AppointmentEntity;
import com.campusmedical.infrastructure.persistence.mysql.entity.ConsultationEntity;
import com.campusmedical.infrastructure.persistence.mysql.entity.DocumentEntity;
import com.campusmedical.infrastructure.persistence.mysql.entity.PrescriptionEntity;
import com.campusmedical.infrastructure.persistence.mysql.entity.PrescriptionItemEntity;
import com.campusmedical.infrastructure.persistence.mysql.repository.ConsultationRepository;
import com.campusmedical.infrastructure.persistence.mysql.repository.DocumentRepository;
import com.campusmedical.infrastructure.persistence.mysql.repository.PrescriptionItemRepository;
import com.campusmedical.infrastructure.persistence.mysql.repository.PrescriptionRepository;
import com.campusmedical.module.appointment.dto.AppointmentDtos;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AppointmentDocumentService {

    private static final DateTimeFormatter FILE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final String FONT_RESOURCE_PATH = "/fonts/simhei.ttf";
    private static final float PAGE_TOP_Y = 800F;
    private static final float PAGE_BOTTOM_Y = 60F;
    private static final float PAGE_LEFT_X = 40F;
    private static final float TITLE_FONT_SIZE = 16F;
    private static final float BODY_FONT_SIZE = 11F;
    private static final float BODY_LINE_HEIGHT = 18F;
    private static final float CONTENT_WIDTH = 515F;

    private final ConsultationRepository consultationRepository;
    private final DocumentRepository documentRepository;
    private final PrescriptionRepository prescriptionRepository;
    private final PrescriptionItemRepository prescriptionItemRepository;
    private final String documentStoragePath;

    public AppointmentDocumentService(
        ConsultationRepository consultationRepository,
        DocumentRepository documentRepository,
        PrescriptionRepository prescriptionRepository,
        PrescriptionItemRepository prescriptionItemRepository,
        @Value("${app.storage.document-path}") String documentStoragePath
    ) {
        this.consultationRepository = consultationRepository;
        this.documentRepository = documentRepository;
        this.prescriptionRepository = prescriptionRepository;
        this.prescriptionItemRepository = prescriptionItemRepository;
        this.documentStoragePath = documentStoragePath;
    }

    public List<AppointmentDtos.DocumentInfo> listDocuments(Long appointmentId) {
        List<AppointmentDtos.DocumentInfo> items = new ArrayList<AppointmentDtos.DocumentInfo>();
        for (DocumentEntity entity : documentRepository.findByAppointment_IdOrderByCreatedAtDesc(appointmentId)) {
            AppointmentDtos.DocumentInfo item = new AppointmentDtos.DocumentInfo();
            item.setId(entity.getId());
            item.setAppointmentId(entity.getAppointment().getId());
            item.setDocType(entity.getDocType());
            item.setFileName(entity.getFileName());
            item.setCreatedAt(entity.getCreatedAt());
            items.add(item);
        }
        return items;
    }

    public DocumentEntity getDocumentEntity(Long appointmentId, String docType) {
        return documentRepository
            .findFirstByAppointment_IdAndDocTypeOrderByCreatedAtDesc(appointmentId, docType)
            .orElseThrow(() -> new NotFoundException("文档不存在"));
    }

    @Transactional(readOnly = true)
    public Resource loadAsResource(DocumentEntity document) {
        DocumentEntity managedDocument = documentRepository.findById(document.getId()).orElse(document);
        Path path = normalizeDocumentPath(managedDocument.getFilePath());
        if (!Files.exists(path)) {
            path = createSeededDocumentIfPossible(path, managedDocument);
        }
        if (!Files.exists(path)) {
            throw new NotFoundException("文档文件不存在");
        }
        return new FileSystemResource(path);
    }

    public DocumentEntity createDiagnosisDocument(AppointmentEntity appointment, ConsultationEntity consultation) {
        List<String> lines = buildDiagnosisLines(appointment, consultation, null);
        return createAndPersistDocument(appointment, "diagnosis", "诊断单", lines);
    }

    public DocumentEntity createPrescriptionDocument(AppointmentEntity appointment, List<PrescriptionItemEntity> items) {
        List<String> lines = new ArrayList<String>();
        lines.add("预约编号: " + safeText(appointment.getQueueNo()));
        lines.add("就诊时间: " + appointment.getVisitDate() + " " + safeText(appointment.getTimeSlot()));
        lines.add("科室: " + safeText(resolveDepartmentName(appointment)));
        lines.add("医生: " + safeText(resolveDoctorName(appointment)));
        lines.add("学生: " + safeText(resolveStudentName(appointment)));
        lines.add("主诉: " + safeText(appointment.getSymptoms()));
        if (items == null || items.isEmpty()) {
            lines.add("处方内容: 无");
        } else {
            lines.add("处方内容:");
            int index = 1;
            for (PrescriptionItemEntity item : items) {
                lines.add(
                    index + ". 药品: " + safeText(item.getName()) +
                    "；用法: " + safeText(item.getDosage()) +
                    "；数量: " + item.getQuantity() + safeText(item.getUnit()) +
                    "；金额: " + item.getTotalPrice()
                );
                index += 1;
            }
        }
        return createAndPersistDocument(appointment, "prescription", "处方单", lines);
    }

    private DocumentEntity createAndPersistDocument(
        AppointmentEntity appointment,
        String docType,
        String title,
        List<String> lines
    ) {
        String fileName = docType + "_" + appointment.getId() + "_" + timestamp() + ".pdf";
        Path filePath = resolveStorageDir().resolve(fileName);
        writePdf(filePath, title, lines);

        DocumentEntity document = new DocumentEntity();
        document.setAppointment(appointment);
        document.setDocType(docType);
        document.setFileName(fileName);
        document.setFilePath(filePath.toString());
        return documentRepository.save(document);
    }

    private void writePdf(Path path, String title, List<String> lines) {
        try {
            Files.createDirectories(path.getParent());
            try (PDDocument document = new PDDocument(); InputStream fontStream = loadFontResource()) {
                PDFont bodyFont = PDType0Font.load(document, fontStream, true);
                PDFont titleFont = bodyFont;

                PDPage page = new PDPage(PDRectangle.A4);
                document.addPage(page);
                PDPageContentStream stream = new PDPageContentStream(document, page);
                try {
                    float y = PAGE_TOP_Y;
                    y = writeLine(stream, titleFont, TITLE_FONT_SIZE, title, y);
                    y -= 12F;

                    for (String line : lines) {
                        List<String> wrappedLines = wrapText(line, bodyFont, BODY_FONT_SIZE, CONTENT_WIDTH);
                        if (wrappedLines.isEmpty()) {
                            wrappedLines.add("");
                        }
                        for (String wrappedLine : wrappedLines) {
                            if (y < PAGE_BOTTOM_Y) {
                                stream.close();
                                page = new PDPage(PDRectangle.A4);
                                document.addPage(page);
                                stream = new PDPageContentStream(document, page);
                                y = PAGE_TOP_Y;
                            }
                            y = writeLine(stream, bodyFont, BODY_FONT_SIZE, wrappedLine, y);
                        }
                    }
                } finally {
                    stream.close();
                }
                document.save(path.toFile());
            }
        } catch (IOException exception) {
            throw new IllegalStateException("生成 PDF 文档失败", exception);
        }
    }

    private float writeLine(PDPageContentStream stream, PDFont font, float fontSize, String text, float y) throws IOException {
        stream.beginText();
        stream.setFont(font, fontSize);
        stream.newLineAtOffset(PAGE_LEFT_X, y);
        stream.showText(text == null ? "" : text);
        stream.endText();
        return y - BODY_LINE_HEIGHT;
    }

    private InputStream loadFontResource() throws IOException {
        InputStream stream = AppointmentDocumentService.class.getResourceAsStream(FONT_RESOURCE_PATH);
        if (stream == null) {
            throw new IOException("Chinese font resource not found: " + FONT_RESOURCE_PATH);
        }
        return stream;
    }

    private List<String> wrapText(String text, PDFont font, float fontSize, float maxWidth) throws IOException {
        List<String> lines = new ArrayList<String>();
        String value = safeText(text);
        if (value.isEmpty()) {
            return lines;
        }

        StringBuilder current = new StringBuilder();
        for (int index = 0; index < value.length(); index += 1) {
            char ch = value.charAt(index);
            if (ch == '\r') {
                continue;
            }
            if (ch == '\n') {
                lines.add(current.toString());
                current.setLength(0);
                continue;
            }
            String candidate = current.toString() + ch;
            float width = font.getStringWidth(candidate) / 1000F * fontSize;
            if (width > maxWidth && current.length() > 0) {
                lines.add(current.toString());
                current.setLength(0);
            }
            current.append(ch);
        }
        if (current.length() > 0) {
            lines.add(current.toString());
        }
        return lines;
    }

    private Path resolveStorageDir() {
        Path path = Paths.get(documentStoragePath);
        if (!path.isAbsolute()) {
            path = path.toAbsolutePath().normalize();
        }
        return path;
    }

    private Path normalizeDocumentPath(String rawPath) {
        Path path = Paths.get(rawPath);
        if (!path.isAbsolute()) {
            return resolveStorageDir().resolve(path).normalize();
        }
        return path.normalize();
    }

    private Path createSeededDocumentIfPossible(Path path, DocumentEntity document) {
        Path storageDir = resolveStorageDir();
        if (!path.startsWith(storageDir)) {
            return path;
        }
        DocumentPayload payload = buildSeededPayload(document);
        writePdf(path, payload.title, payload.lines);
        return path;
    }

    private DocumentPayload buildSeededPayload(DocumentEntity document) {
        AppointmentEntity appointment = document.getAppointment();
        ConsultationEntity consultation = consultationRepository.findByAppointment_Id(appointment.getId()).orElse(null);
        if ("diagnosis".equals(document.getDocType())) {
            return new DocumentPayload("诊断单", buildDiagnosisLines(appointment, consultation, document));
        }
        return new DocumentPayload("处方单", buildPrescriptionLines(appointment, consultation, document));
    }

    private List<String> buildDiagnosisLines(
        AppointmentEntity appointment,
        ConsultationEntity consultation,
        DocumentEntity document
    ) {
        List<String> lines = buildAppointmentHeaderLines(appointment, document);
        if (consultation == null) {
            lines.add("诊断分类: 无");
            lines.add("体征: 无");
            lines.add("诊断结果: 无");
            lines.add("医生建议: 无");
            return lines;
        }
        lines.add("诊断分类: " + safeText(consultation.getCategory()));
        lines.add("体征: " + safeText(consultation.getSigns()));
        lines.add("诊断结果: " + safeText(consultation.getConclusion()));
        lines.add("医生建议: " + safeText(consultation.getAdvice()));
        return lines;
    }

    private List<String> buildPrescriptionLines(
        AppointmentEntity appointment,
        ConsultationEntity consultation,
        DocumentEntity document
    ) {
        List<String> lines = buildAppointmentHeaderLines(appointment, document);
        if (consultation == null) {
            lines.add("处方备注: 无");
            lines.add("处方内容: 无");
            return lines;
        }

        PrescriptionEntity prescription = prescriptionRepository.findByConsultation_Id(consultation.getId()).orElse(null);
        lines.add("处方备注: " + safeText(prescription == null ? null : prescription.getNote()));
        List<PrescriptionItemEntity> items = prescription == null
            ? new ArrayList<PrescriptionItemEntity>()
            : prescriptionItemRepository.findByPrescription_IdOrderByIdAsc(prescription.getId());
        if (items.isEmpty()) {
            lines.add("处方内容: 无");
            return lines;
        }

        lines.add("处方内容:");
        int index = 1;
        for (PrescriptionItemEntity item : items) {
            lines.add(
                index + ". 药品: " + safeText(item.getName()) +
                "；用法: " + safeText(item.getDosage()) +
                "；数量: " + item.getQuantity() + safeText(item.getUnit()) +
                "；金额: " + item.getTotalPrice()
            );
            index += 1;
        }
        return lines;
    }

    private List<String> buildAppointmentHeaderLines(AppointmentEntity appointment, DocumentEntity document) {
        List<String> lines = new ArrayList<String>();
        lines.add("预约ID: " + appointment.getId());
        lines.add("预约编号: " + safeText(appointment.getQueueNo()));
        lines.add("就诊时间: " + appointment.getVisitDate() + " " + safeText(appointment.getTimeSlot()));
        lines.add("科室: " + safeText(resolveDepartmentName(appointment)));
        lines.add("医生: " + safeText(resolveDoctorName(appointment)));
        lines.add("学生: " + safeText(resolveStudentName(appointment)));
        lines.add("主诉: " + safeText(appointment.getSymptoms()));
        if (document != null) {
            lines.add("文档文件: " + safeText(document.getFileName()));
        }
        return lines;
    }

    private String timestamp() {
        return LocalDateTime.now(ZoneOffset.UTC).format(FILE_TIME_FORMATTER);
    }

    private String resolveDoctorName(AppointmentEntity appointment) {
        if (appointment.getDoctor() == null || appointment.getDoctor().getUser() == null) {
            return "未知";
        }
        return appointment.getDoctor().getUser().getFullName();
    }

    private String resolveStudentName(AppointmentEntity appointment) {
        if (appointment.getStudent() == null || appointment.getStudent().getUser() == null) {
            return "未知";
        }
        return appointment.getStudent().getUser().getFullName();
    }

    private String resolveDepartmentName(AppointmentEntity appointment) {
        if (appointment.getDepartment() != null) {
            return appointment.getDepartment().getName();
        }
        if (appointment.getDoctor() != null && appointment.getDoctor().getDepartmentRel() != null) {
            return appointment.getDoctor().getDepartmentRel().getName();
        }
        return "未知";
    }

    private String safeText(String value) {
        if (value == null) {
            return "";
        }
        String normalized = value.replace('\t', ' ').replace('\u00A0', ' ').trim();
        StringBuilder builder = new StringBuilder();
        char[] chars = normalized.toCharArray();
        for (char ch : chars) {
            if (!Character.isISOControl(ch) || ch == '\n') {
                builder.append(ch);
            }
        }
        return builder.toString();
    }

    private static final class DocumentPayload {

        private final String title;
        private final List<String> lines;

        private DocumentPayload(String title, List<String> lines) {
            this.title = title;
            this.lines = lines;
        }
    }
}
