<?php
require_once __DIR__ . '/helpers.php';
webflow_boot();
$pages = ['login', 'adminHome', 'userHome'];
$to = $_GET['to'] ?? '';
if (!in_array($to, $pages, true)) {
    $to = 'login';
}
webflow_logout();
webflow_go($to . '.php');
