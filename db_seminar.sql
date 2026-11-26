-- phpMyAdmin SQL Dump
-- version 5.2.3
-- https://www.phpmyadmin.net/
--
-- Host: 127.0.0.1
-- Waktu pembuatan: 26 Nov 2026 pada 05.06
-- Versi server: 10.11.16-MariaDB
-- Versi PHP: 8.4.27

SET SQL_MODE = "NO_AUTO_VALUE_ON_ZERO";
START TRANSACTION;
SET time_zone = "+00:00";


/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!40101 SET NAMES utf8mb4 */;

--
-- Basis data: `db_seminar`
--
CREATE DATABASE IF NOT EXISTS `db_seminar` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE `db_seminar`;

-- --------------------------------------------------------

--
-- Struktur dari tabel `certificate`
--

CREATE TABLE `certificate` (
  `certificate_number` varchar(40) NOT NULL,
  `registration_id` varchar(40) NOT NULL,
  `participant_id` varchar(40) NOT NULL,
  `seminar_id` varchar(40) NOT NULL,
  `issued_at` datetime NOT NULL,
  `pdf_path` varchar(500) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------

--
-- Struktur dari tabel `certificate_template`
--

CREATE TABLE `certificate_template` (
  `seminar_id` varchar(40) NOT NULL,
  `image_path` varchar(500) DEFAULT NULL,
  `text_x_percent` int(11) NOT NULL DEFAULT 50,
  `text_y_percent` int(11) NOT NULL DEFAULT 70,
  `font_size` int(11) NOT NULL DEFAULT 24
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------

--
-- Struktur dari tabel `participant`
--

CREATE TABLE `participant` (
  `id` varchar(40) NOT NULL,
  `name` varchar(150) NOT NULL,
  `identity_number` varchar(40) NOT NULL,
  `institution` varchar(150) NOT NULL,
  `study_program` varchar(120) NOT NULL,
  `email` varchar(150) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------

--
-- Struktur dari tabel `registration`
--

CREATE TABLE `registration` (
  `id` varchar(40) NOT NULL,
  `seminar_id` varchar(40) NOT NULL,
  `participant_id` varchar(40) NOT NULL,
  `registered_at` datetime NOT NULL,
  `attendance_status` enum('UNCONFIRMED','PRESENT','ABSENT','EXCUSED','CANCELLED') NOT NULL DEFAULT 'UNCONFIRMED'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------

--
-- Struktur dari tabel `seminar`
--

CREATE TABLE `seminar` (
  `id` varchar(40) NOT NULL,
  `title` varchar(255) NOT NULL,
  `theme` varchar(255) DEFAULT NULL,
  `faculty` varchar(120) NOT NULL,
  `seminar_date` date NOT NULL,
  `location` varchar(200) NOT NULL,
  `registrant_count` int(11) NOT NULL DEFAULT 0,
  `status` enum('DRAFT','PUBLISHED','ACTIVE','UPCOMING','COMPLETED') NOT NULL,
  `poster_resource` varchar(500) DEFAULT NULL,
  `description` text DEFAULT NULL,
  `target_mode` varchar(60) NOT NULL DEFAULT 'Semua Fakultas',
  `target_faculties` varchar(500) DEFAULT NULL,
  `start_time` time DEFAULT NULL,
  `end_time` time DEFAULT NULL,
  `registration_open` date DEFAULT NULL,
  `registration_close` date DEFAULT NULL,
  `quota` int(11) NOT NULL DEFAULT 0,
  `certificate_mode` varchar(40) NOT NULL DEFAULT 'standard',
  `certificate_background` varchar(500) DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------

--
-- Struktur dari tabel `user_account`
--

CREATE TABLE `user_account` (
  `username` varchar(60) NOT NULL,
  `role` enum('ADMIN','STUDENT') NOT NULL,
  `participant_id` varchar(40) DEFAULT NULL,
  `password_salt` varchar(255) NOT NULL,
  `password_hash` varchar(255) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Indeks untuk tabel yang dibuang
--

--
-- Indeks untuk tabel `certificate`
--
ALTER TABLE `certificate`
  ADD PRIMARY KEY (`certificate_number`),
  ADD UNIQUE KEY `registration_id` (`registration_id`);

--
-- Indeks untuk tabel `certificate_template`
--
ALTER TABLE `certificate_template`
  ADD PRIMARY KEY (`seminar_id`);

--
-- Indeks untuk tabel `participant`
--
ALTER TABLE `participant`
  ADD PRIMARY KEY (`id`);

--
-- Indeks untuk tabel `registration`
--
ALTER TABLE `registration`
  ADD PRIMARY KEY (`id`),
  ADD KEY `seminar_id` (`seminar_id`),
  ADD KEY `participant_id` (`participant_id`);

--
-- Indeks untuk tabel `seminar`
--
ALTER TABLE `seminar`
  ADD PRIMARY KEY (`id`);

--
-- Indeks untuk tabel `user_account`
--
ALTER TABLE `user_account`
  ADD PRIMARY KEY (`username`),
  ADD KEY `participant_id` (`participant_id`);

--
-- Ketidakleluasaan untuk tabel pelimpahan (Dumped Tables)
--

--
-- Ketidakleluasaan untuk tabel `certificate`
--
ALTER TABLE `certificate`
  ADD CONSTRAINT `certificate_ibfk_1` FOREIGN KEY (`registration_id`) REFERENCES `registration` (`id`) ON DELETE CASCADE;

--
-- Ketidakleluasaan untuk tabel `certificate_template`
--
ALTER TABLE `certificate_template`
  ADD CONSTRAINT `certificate_template_ibfk_1` FOREIGN KEY (`seminar_id`) REFERENCES `seminar` (`id`) ON DELETE CASCADE;

--
-- Ketidakleluasaan untuk tabel `registration`
--
ALTER TABLE `registration`
  ADD CONSTRAINT `registration_ibfk_1` FOREIGN KEY (`seminar_id`) REFERENCES `seminar` (`id`) ON DELETE CASCADE,
  ADD CONSTRAINT `registration_ibfk_2` FOREIGN KEY (`participant_id`) REFERENCES `participant` (`id`) ON DELETE CASCADE;

--
-- Ketidakleluasaan untuk tabel `user_account`
--
ALTER TABLE `user_account`
  ADD CONSTRAINT `user_account_ibfk_1` FOREIGN KEY (`participant_id`) REFERENCES `participant` (`id`) ON DELETE CASCADE;
COMMIT;

/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
