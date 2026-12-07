package fr.stocksecure;

import org.springframework.http.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestControllerAdvice class Errors {
 @ExceptionHandler(MethodArgumentNotValidException.class) ResponseEntity<Map<String,Object>> invalid(MethodArgumentNotValidException e){return ResponseEntity.badRequest().body(Map.of("status",400,"message","Données invalides"));}
 @ExceptionHandler(org.springframework.dao.DataIntegrityViolationException.class) ResponseEntity<Map<String,Object>> duplicate(){return ResponseEntity.status(409).body(Map.of("status",409,"message","Conflit de données : vérifiez les valeurs uniques et les éléments liés à un historique."));}
 @ExceptionHandler(org.springframework.web.server.ResponseStatusException.class) ResponseEntity<Map<String,Object>> status(org.springframework.web.server.ResponseStatusException e){int code=e.getStatusCode().value();return ResponseEntity.status(code).body(Map.of("status",code,"message",Objects.toString(e.getReason(),"Erreur")));}
 @ExceptionHandler(Exception.class) ResponseEntity<Map<String,Object>> internal(Exception e){return ResponseEntity.internalServerError().body(Map.of("status",500,"message","Erreur interne"));}
}
