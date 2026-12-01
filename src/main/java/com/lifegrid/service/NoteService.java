package com.lifegrid.service;

import com.lifegrid.dto.NoteDtos;
import com.lifegrid.entity.Note;
import com.lifegrid.exception.ResourceNotFoundException;
import com.lifegrid.repository.NoteRepository;
import com.lifegrid.repository.UserRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class NoteService {

    private final NoteRepository notes;
    private final UserRepository users;

    public NoteService(NoteRepository notes, UserRepository users) {
        this.notes = notes;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public List<NoteDtos.Response> list(Long userId, String q, String category) {
        Specification<Note> spec = (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            p.add(cb.equal(root.get("user").get("id"), userId));
            String cat = Text.clean(category);
            if (cat != null) p.add(cb.equal(cb.lower(root.<String>get("category")), cat.toLowerCase()));
            String text = Text.clean(q);
            if (text != null) {
                String like = "%" + text.toLowerCase() + "%";
                p.add(cb.or(cb.like(cb.lower(root.<String>get("title")), like),
                        cb.like(cb.lower(root.<String>get("content")), like)));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
        return notes.findAll(spec, Sort.by(Sort.Direction.DESC, "updatedAt", "id")).stream().map(this::toResponse).toList();
    }

    @Transactional
    public NoteDtos.Response create(Long userId, NoteDtos.Request request) {
        Note note = new Note();
        note.setUser(users.getReferenceById(userId));
        apply(note, request);
        return toResponse(notes.save(note));
    }

    @Transactional
    public NoteDtos.Response update(Long userId, Long id, NoteDtos.Request request) {
        Note note = find(userId, id);
        apply(note, request);
        return toResponse(note);
    }

    @Transactional
    public void delete(Long userId, Long id) {
        notes.delete(find(userId, id));
    }

    private Note find(Long userId, Long id) {
        return notes.findByIdAndUserId(id, userId).orElseThrow(() -> new ResourceNotFoundException("Note"));
    }

    private void apply(Note note, NoteDtos.Request request) {
        note.setTitle(request.title().trim());
        note.setContent(request.content() == null ? "" : request.content());
        note.setCategory(Text.cleanOr(request.category(), "General"));
    }

    private NoteDtos.Response toResponse(Note n) {
        return new NoteDtos.Response(n.getId(), n.getTitle(), n.getContent(), n.getCategory(), n.getCreatedAt(), n.getUpdatedAt());
    }
}
