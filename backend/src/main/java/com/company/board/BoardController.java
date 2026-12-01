package com.company.board;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.Principal;
import java.time.Instant;
import java.util.List;
import org.springframework.http.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
class BoardController {
    private final UserRepository users; private final PostRepository posts;
    private final CommentRepository comments; private final AttachmentRepository attachments;
    BoardController(UserRepository users, PostRepository posts, CommentRepository comments, AttachmentRepository attachments) {
        this.users=users; this.posts=posts; this.comments=comments; this.attachments=attachments;
    }
    record PostInput(@NotBlank @Size(max=200) String title, @NotBlank @Size(max=20000) String content) {}
    record CommentInput(@NotBlank @Size(max=3000) String content) {}
    record CommentView(Long id, String content, UserView author, Instant createdAt) {
        static CommentView from(BoardComment c) { return new CommentView(c.id,c.content,UserView.from(c.author),c.createdAt); }
    }
    record AttachmentView(Long id, String name, long size) {
        static AttachmentView from(BoardAttachment a) { return new AttachmentView(a.id,a.name,a.size); }
    }
    record PostView(Long id, String title, String content, UserView author, Instant createdAt, Instant updatedAt,
                    List<CommentView> comments, List<AttachmentView> attachments) {
        static PostView from(BoardPost p) { return new PostView(p.id,p.title,p.content,UserView.from(p.author),p.createdAt,p.updatedAt,
            p.comments.stream().map(CommentView::from).toList(),p.attachments.stream().map(AttachmentView::from).toList()); }
    }
    private BoardUser current(Principal principal) { return users.findByUsername(principal.getName()).orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED)); }
    private BoardPost post(Long id) { return posts.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "게시글을 찾을 수 없습니다.")); }
    private void canEdit(BoardUser user, BoardUser author) {
        if (!user.id.equals(author.id) && !"ADMIN".equals(user.role)) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "수정 권한이 없습니다.");
    }
    @GetMapping("/posts") @Transactional(readOnly=true) List<PostView> list(@RequestParam(defaultValue="") String search) {
        var items = search.isBlank() ? posts.findAllByOrderByCreatedAtDesc() : posts.findByTitleContainingIgnoreCaseOrContentContainingIgnoreCaseOrderByCreatedAtDesc(search,search);
        return items.stream().map(PostView::from).toList();
    }
    @GetMapping("/posts/{id}") @Transactional(readOnly=true) PostView detail(@PathVariable Long id) { return PostView.from(post(id)); }
    @PostMapping("/posts") @ResponseStatus(HttpStatus.CREATED) @Transactional PostView create(@Valid @RequestBody PostInput body, Principal principal) {
        BoardPost p = new BoardPost(); p.title=body.title().trim(); p.content=body.content(); p.author=current(principal); return PostView.from(posts.save(p));
    }
    @PutMapping("/posts/{id}") @Transactional PostView update(@PathVariable Long id,@Valid @RequestBody PostInput body,Principal principal) {
        BoardPost p=post(id); canEdit(current(principal),p.author); p.title=body.title().trim(); p.content=body.content(); p.updatedAt=Instant.now(); return PostView.from(p);
    }
    @DeleteMapping("/posts/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) @Transactional void delete(@PathVariable Long id,Principal principal) {
        BoardPost p=post(id); canEdit(current(principal),p.author); posts.delete(p);
    }
    @PostMapping("/posts/{id}/comments") @ResponseStatus(HttpStatus.CREATED) @Transactional CommentView comment(@PathVariable Long id,@Valid @RequestBody CommentInput body,Principal principal) {
        BoardComment c=new BoardComment(); c.post=post(id); c.author=current(principal); c.content=body.content().trim(); return CommentView.from(comments.save(c));
    }
    @DeleteMapping("/posts/{id}/comments/{commentId}") @ResponseStatus(HttpStatus.NO_CONTENT) @Transactional void deleteComment(@PathVariable Long id,@PathVariable Long commentId,Principal principal) {
        BoardComment c=comments.findById(commentId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!c.post.id.equals(id)) throw new ResponseStatusException(HttpStatus.NOT_FOUND); canEdit(current(principal),c.author); comments.delete(c);
    }
    @PostMapping(value="/posts/{id}/attachments", consumes=MediaType.MULTIPART_FORM_DATA_VALUE) @ResponseStatus(HttpStatus.CREATED) @Transactional
    AttachmentView upload(@PathVariable Long id,@RequestPart("file") MultipartFile file,Principal principal) throws IOException {
        BoardPost p=post(id); canEdit(current(principal),p.author);
        if (file.isEmpty() || file.getSize()>10*1024*1024) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"파일은 10MB 이하이어야 합니다.");
        String name=file.getOriginalFilename()==null ? "attachment" : file.getOriginalFilename().replace('\\','/');
        name=name.substring(name.lastIndexOf('/')+1).replaceAll("[\\p{Cntrl}]", "_");
        if (name.isBlank()) name="attachment"; if (name.length()>255) name=name.substring(name.length()-255);
        BoardAttachment a=new BoardAttachment(); a.post=p; a.name=name; a.size=file.getSize(); a.data=file.getBytes(); return AttachmentView.from(attachments.save(a));
    }
    @GetMapping("/attachments/{id}") @Transactional(readOnly=true) ResponseEntity<byte[]> download(@PathVariable Long id) {
        BoardAttachment a=attachments.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_OCTET_STREAM).header("X-Content-Type-Options","nosniff")
            .header(HttpHeaders.CONTENT_DISPOSITION,ContentDisposition.attachment().filename(a.name,StandardCharsets.UTF_8).build().toString()).body(a.data);
    }
    @DeleteMapping("/attachments/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) @Transactional void deleteAttachment(@PathVariable Long id,Principal principal) {
        BoardAttachment a=attachments.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND)); canEdit(current(principal),a.post.author); attachments.delete(a);
    }
}

