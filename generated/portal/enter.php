<?php
require_once __DIR__ . '/helpers.php';
webflow_boot();
webflow_seed(['visits' => 0]);
if (array_key_exists('student', $_POST)) {
    webflow_set('student', $_POST['student']);
}
if (webflow_empty(webflow_val('student'))) {
    webflow_flash('Name required');
    webflow_go('home.php');
} else {
    webflow_set('visits', (webflow_num(webflow_val('visits')) + webflow_num(1)));
    webflow_go('board.php');
}
webflow_go('home.php');
