package com.company.board;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.*;

@Entity
@Table(name="board_users")
class BoardUser {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
    @Column(nullable=false, unique=true, length=80) public String username;
    @Column(nullable=false) public String passwordHash;
    @Column(nullable=false, length=100) public String displayName;
    @Column(nullable=false, length=10) public String role;
}
@Entity
class BoardPost {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
    @Column(nullable=false, length=200) public String title;
    @Column(nullable=false, length=20000) public String content;
    @ManyToOne(optional=false) public BoardUser author;
    @Column(nullable=false) public Instant createdAt = Instant.now();
    @Column(nullable=false) public Instant updatedAt = Instant.now();
    @OneToMany(mappedBy="post", cascade=CascadeType.ALL, orphanRemoval=true) @OrderBy("createdAt ASC") public List<BoardComment> comments = new ArrayList<>();
    @OneToMany(mappedBy="post", cascade=CascadeType.ALL, orphanRemoval=true) public List<BoardAttachment> attachments = new ArrayList<>();
}
@Entity
class BoardComment {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
    @Column(nullable=false, length=3000) public String content;
    @ManyToOne(optional=false) public BoardUser author;
    @ManyToOne(optional=false) public BoardPost post;
    @Column(nullable=false) public Instant createdAt = Instant.now();
}
@Entity
class BoardAttachment {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
    @Column(nullable=false, length=255) public String name;
    @Column(nullable=false) public long size;
    @Lob @Column(nullable=false) public byte[] data;
    @ManyToOne(optional=false) public BoardPost post;
}
