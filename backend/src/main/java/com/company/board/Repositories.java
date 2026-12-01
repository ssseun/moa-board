package com.company.board;

import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

interface UserRepository extends JpaRepository<BoardUser, Long> {
    Optional<BoardUser> findByUsername(String username);
    long countByRole(String role);
}
interface PostRepository extends JpaRepository<BoardPost, Long> {
    List<BoardPost> findAllByOrderByCreatedAtDesc();
    List<BoardPost> findByTitleContainingIgnoreCaseOrContentContainingIgnoreCaseOrderByCreatedAtDesc(String title, String content);
}
interface CommentRepository extends JpaRepository<BoardComment, Long> {}
interface AttachmentRepository extends JpaRepository<BoardAttachment, Long> {}
