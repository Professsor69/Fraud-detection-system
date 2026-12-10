package com.example.fraud.service;

import com.example.fraud.dto.AuditLogDTO;
import com.example.fraud.dto.TransactionResponseDTO;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CsvExportService {

    public String toTransactionsCsv(List<TransactionResponseDTO> transactions) {
        StringBuilder sb = new StringBuilder();
        sb.append("Ref,Username,Amount,Currency,Location,Merchant,MaskedCard,RiskScore,Status,TriggeredRules,EvalTimeMs,Disputed,DisputeReason,Timestamp\n");
        for (TransactionResponseDTO t : transactions) {
            sb.append(csv(t.transactionRef())).append(',')
              .append(csv(t.username())).append(',')
              .append(t.amount()).append(',')
              .append(csv(t.currency())).append(',')
              .append(csv(t.location())).append(',')
              .append(csv(t.merchantName())).append(',')
              .append(csv(t.maskedCardNumber())).append(',')
              .append(t.riskScore()).append(',')
              .append(t.status()).append(',')
              .append(csv(String.join("; ", t.triggeredRules()))).append(',')
              .append(t.evaluationTimeMs()).append(',')
              .append(t.disputed()).append(',')
              .append(csv(t.disputeReason())).append(',')
              .append(csv(t.timestamp() != null ? t.timestamp().toString() : ""))
              .append('\n');
        }
        return sb.toString();
    }

    public String toAuditLogsCsv(List<AuditLogDTO> logs) {
        StringBuilder sb = new StringBuilder();
        sb.append("Id,Timestamp,ActorEmail,ActorRole,Action,TargetType,TargetId,Details,IpAddress\n");
        for (AuditLogDTO l : logs) {
            sb.append(l.id()).append(',')
              .append(csv(l.timestamp() != null ? l.timestamp().toString() : "")).append(',')
              .append(csv(l.actorEmail())).append(',')
              .append(csv(l.actorRole())).append(',')
              .append(csv(l.action())).append(',')
              .append(csv(l.targetType())).append(',')
              .append(csv(l.targetId())).append(',')
              .append(csv(l.details())).append(',')
              .append(csv(l.ipAddress()))
              .append('\n');
        }
        return sb.toString();
    }

    private static String csv(String value) {
        if (value == null) {
            return "";
        }
        String escaped = value.replace("\"", "\"\"");
        if (escaped.contains(",") || escaped.contains("\"") || escaped.contains("\n") || escaped.contains("\r")) {
            return "\"" + escaped + "\"";
        }
        return escaped;
    }
}
