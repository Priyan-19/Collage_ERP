import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:campus_cloud_parent/app.dart';

void main() {
  testWidgets('CampusCloudApp boots cleanly', (WidgetTester tester) async {
    await tester.pumpWidget(const ProviderScope(child: CampusCloudApp(showSplash: false)));
    expect(find.byType(MaterialApp), findsOneWidget);
  });
}
